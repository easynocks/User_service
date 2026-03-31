package com.msk.user.config.websocketconfig;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.constant.PackageNameConstant;
import java.util.Optional;
import lombok.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * Intercepts WebSocket STOMP channel events to manage
 * user session lifecycle and log subscription tracking.
 *
 * <p>This interceptor:
 * <ul>
 *   <li>Registers user sessions on CONNECT</li>
 *   <li>Unregisters sessions on DISCONNECT</li>
 *   <li>Tracks log topic subscriptions per loginId</li>
 * </ul>
 *
 * <p>Main purpose is to ensure that log streaming
 * is correctly associated with authenticated user sessions.
 *
 * @author Kousik Manik
 */
@Component
public class UserSessionChannelInterceptor implements ChannelInterceptor {

  private static final Logger logger =
      LoggerFactory.getLogger(UserSessionChannelInterceptor.class);

  private final UserSessionRegistry sessionRegistry;
  private final SimpMessagingTemplate messagingTemplate;

  /**
   * Constructs the {@link UserSessionChannelInterceptor}.
   *
   * @param sessionRegistry registry used to track active user sessions
   * @param messagingTemplate messaging template for WebSocket communication
   */
  public UserSessionChannelInterceptor(
      UserSessionRegistry sessionRegistry,
      @Lazy SimpMessagingTemplate messagingTemplate) {
    this.sessionRegistry = sessionRegistry;
    this.messagingTemplate = messagingTemplate;
  }

  /**
   * Intercepts STOMP messages before they are sent to the channel.
   *
   * <p>Handles the following STOMP commands:
   * <ul>
   *   <li>{@link StompCommand#CONNECT} – registers a new user session</li>
   *   <li>{@link StompCommand#DISCONNECT} – unregisters an existing session</li>
   *   <li>{@link StompCommand#SUBSCRIBE} – tracks log topic subscription</li>
   *   <li>{@link StompCommand#UNSUBSCRIBE} – tracks log topic unsubscription</li>
   * </ul>
   *
   * @param message the STOMP message
   * @param channel the message channel
   * @return the message to be sent further in the channel
   */
  @Override
  public Message<?> preSend(
      @NonNull Message<?> message,
      @NonNull MessageChannel channel) {

    StompHeaderAccessor accessor =
        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

    if (accessor == null) {
      return message;
    }

    StompCommand command = accessor.getCommand();

    /* ---------------- CONNECT ---------------- */
    if (StompCommand.CONNECT.equals(command)) {

      String loginId =
          accessor.getFirstNativeHeader(Literal.userId);
      String sessionId = accessor.getSessionId();

      if (loginId != null && sessionId != null) {
        sessionRegistry.registerSession(loginId, sessionId);
        int sessionCount = sessionRegistry.getSessionIds(loginId).size();

        logger.info(
            "WebSocket CONNECT | loginId={} | sessionId={} | activeSessions={}",
            loginId,
            sessionId,
            sessionCount
        );
      }

      /* ---------------- DISCONNECT ---------------- */
    } else if (StompCommand.DISCONNECT.equals(command)) {

      String sessionId = accessor.getSessionId();

      if (sessionId != null) {
        sessionRegistry.unregisterSessionBySessionId(sessionId);
        logger.info(
            "WebSocket DISCONNECT | sessionId={}",
            sessionId
        );
      }

      /* ---------------- SUBSCRIBE ---------------- */
    } else if (StompCommand.SUBSCRIBE.equals(command)) {

      String destination = accessor.getDestination();
      String sessionId = accessor.getSessionId();

      Optional<String> loginIdOpt =
          sessionRegistry.getLoginIdBySessionId(sessionId);

      if (loginIdOpt.isPresent()) {
        String loginId = loginIdOpt.get();

        if (destination != null
            && destination.startsWith("/topic/logs/")
            && destination.endsWith("/" + loginId)) {

          sessionRegistry.onLogSubscribe(loginId);

          logger.info(
              "WebSocket SUBSCRIBE | loginId={} | destination={}",
              loginId,
              destination
          );
        } else {
          logger.warn(
              "WebSocket SUBSCRIBE rejected | sessionId={} | destination={}",
              sessionId,
              destination
          );
        }
      }

      /* ---------------- UNSUBSCRIBE ---------------- */
    } else if (StompCommand.UNSUBSCRIBE.equals(command)) {

      String sessionId = accessor.getSessionId();
      Optional<String> loginIdOpt =
          sessionRegistry.getLoginIdBySessionId(sessionId);

      loginIdOpt.ifPresent(loginId -> {
        sessionRegistry.onLogUnsubscribe(loginId);
        logger.info(
            "WebSocket UNSUBSCRIBE | loginId={} | sessionId={}",
            loginId,
            sessionId
        );
      });
    }

    return message;
  }
}