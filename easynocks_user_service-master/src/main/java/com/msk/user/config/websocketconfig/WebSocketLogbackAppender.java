package com.msk.user.config.websocketconfig;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.util.MimeTypeUtils;

/**
 * Custom Logback appender that streams application logs
 * to WebSocket clients in real time.
 *
 * <p>Logs are forwarded only when at least one user
 * is actively subscribed to the logs view.
 *
 * <p>This appender integrates Logback with Spring WebSocket
 * infrastructure using {@link SimpMessagingTemplate}.
 *
 * <p><strong>Thread safety:</strong> This appender is safe to use
 * in concurrent logging environments.
 *
 * @author Kousik Manik
 */
public class WebSocketLogbackAppender
    extends AppenderBase<ILoggingEvent> {

  private static final Logger logger =
      LoggerFactory.getLogger(WebSocketLogbackAppender.class);

  /**
   * Spring WebSocket messaging template used to
   * publish log messages to STOMP destinations.
   */
  private static volatile SimpMessagingTemplate messagingTemplate;

  /**
   * Registry tracking active WebSocket sessions
   * and log subscriptions per user.
   */
  private static volatile UserSessionRegistry sessionRegistry;

  /**
   * Injects the {@link SimpMessagingTemplate} from the Spring context.
   *
   * <p>This method must be called once during application startup
   * before any log events are processed.
   *
   * @param template the Spring messaging template
   */
  public static void setMessagingTemplate(SimpMessagingTemplate template) {
    messagingTemplate = template;
    logger.info(
        "SimMessagingTemplate injected into WebSocketLogbackAppender"
    );
  }

  /**
   * Injects the {@link UserSessionRegistry} from the Spring context.
   *
   * <p>This method must be called once during application startup
   * before any log events are processed.
   *
   * @param registry the user session registry
   */
  public static void setSessionRegistry(UserSessionRegistry registry) {
    sessionRegistry = registry;
    logger.info(
        "UserSessionRegistry injected into WebSocketLogbackAppender"
    );
  }

  /**
   * Appends a logging event and forwards it to
   * all active WebSocket log subscribers.
   *
   * <p>If no users are currently subscribed to logs,
   * the event is silently ignored to avoid unnecessary processing.
   *
   * @param event the logging event
   */
  @Override
  protected void append(ILoggingEvent event) {

    // Appender not yet initialized with Spring beans
    if (messagingTemplate == null || sessionRegistry == null) {
      logger.info(
          "WebSocketLogbackAppender not initialized yet; skipping log event"
      );
      return;
    }

    // No active log subscribers
    if (!sessionRegistry.hasLogSubscribers()) {
      return;
    }


    WebSocketLogEvent payload =
        new WebSocketLogEvent(
            event.getTimeStamp(),
            event.getLevel().toString(),
            event.getLoggerName(),
            event.getThreadName(),
            event.getFormattedMessage(),
            event.getMDCPropertyMap()
        );

    Message<WebSocketLogEvent> message =
        MessageBuilder
            .withPayload(payload)
            .setHeader(
                MessageHeaders.CONTENT_TYPE,
                MimeTypeUtils.APPLICATION_JSON
            )
            .build();

    for (String loginId : sessionRegistry.getLogSubscriberLoginIds()) {
      String destination = "/topic/logs/" + loginId;

      try {
        messagingTemplate.convertAndSend(destination, message);
      } catch (Exception ex) {
        logger.error(
            "Failed to send log message to WebSocket | loginId={}",
            loginId,
            ex
        );
      }
    }
  }

  /**
   * Lifecycle callback invoked when the appender is started.
   *
   * <p>Used for diagnostic logging only.
   */
  @Override
  public void start() {
    super.start();
    logger.info("WebSocketLogbackAppender started");
  }

  /**
   * Lifecycle callback invoked when the appender is stopped.
   *
   * <p>Used for diagnostic logging only.
   */
  @Override
  public void stop() {
    logger.info("WebSocketLogbackAppender stopped");
    super.stop();
  }
}
