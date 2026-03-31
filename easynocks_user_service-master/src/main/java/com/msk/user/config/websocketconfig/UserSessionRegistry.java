package com.msk.user.config.websocketconfig;

import com.easynoks.database.constant.Literal;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Registry that maintains WebSocket session information per user.
 *
 * <p>This class tracks:
 * <ul>
 *   <li>Active WebSocket sessions per loginId</li>
 *   <li>Mapping of sessionId to loginId</li>
 *   <li>Active log subscriptions per loginId</li>
 * </ul>
 *
 * <p>All operations are thread-safe and designed
 * to work in a concurrent WebSocket environment.
 *
 * @author Kousik Manik
 */
@Component
public class UserSessionRegistry {

  private static final Logger logger =
      LoggerFactory.getLogger(UserSessionRegistry.class);

  /**
   * loginId -> set of active WebSocket sessionIds.
   */
  private final Map<String, Set<String>> loginIdToSessionIds =
      new ConcurrentHashMap<>();

  /**
   * sessionId -> loginId (used for cleanup on disconnect).
   */
  private final Map<String, String> sessionIdToLoginId =
      new ConcurrentHashMap<>();

  /**
   * loginId -> number of active log subscribers.
   */
  private final Map<String, Integer> logSubscribers =
      new ConcurrentHashMap<>();

  /**
   * Registers a new WebSocket session for a given loginId.
   *
   * @param loginId   the user login identifier
   * @param sessionId the WebSocket session identifier
   */
  public void registerSession(String loginId, String sessionId) {
    loginIdToSessionIds
        .computeIfAbsent(loginId, k -> ConcurrentHashMap.newKeySet())
        .add(sessionId);

    sessionIdToLoginId.put(sessionId, loginId);

    logger.info(
        "Registered WebSocket session | loginId={} | sessionId={}",
        loginId,
        sessionId
    );

    logger.debug(
        "Active sessions for loginId={} -> {}",
        loginId,
        loginIdToSessionIds.get(loginId)
    );
  }

  /**
   * Unregisters a WebSocket session using its sessionId.
   *
   * <p>If the user has no remaining sessions,
   * the loginId entry is removed from the registry.
   *
   * @param sessionId the WebSocket session identifier
   */
  public void unregisterSessionBySessionId(String sessionId) {
    String loginId = sessionIdToLoginId.remove(sessionId);

    if (loginId == null) {
      logger.warn(
          "Attempted to unregister unknown sessionId={}",
          sessionId
      );
      return;
    }

    Set<String> sessions = loginIdToSessionIds.get(loginId);
    if (sessions != null) {
      sessions.remove(sessionId);

      logger.info(
          "Unregistered WebSocket session | loginId={} | sessionId={}",
          loginId,
          sessionId
      );

      if (sessions.isEmpty()) {
        loginIdToSessionIds.remove(loginId);
        logger.info(
            "Removed loginId={} from registry (no active sessions)",
            loginId
        );
      } else {
        logger.debug(
            "Remaining sessions for loginId={} -> {}",
            loginId,
            sessions
        );
      }
    }
  }

  /**
   * Retrieves all active WebSocket sessionIds for a loginId.
   *
   * @param loginId the user login identifier
   * @return an unmodifiable set of sessionIds
   */
  public Set<String> getSessionIds(String loginId) {
    Set<String> sessions =
        loginIdToSessionIds.getOrDefault(loginId, Collections.emptySet());

    logger.debug(
        "Fetched sessions for loginId={} -> {}",
        loginId,
        sessions
    );

    return sessions;
  }

  /**
   * Checks whether any session exists for the given loginId.
   *
   * @param loginId the user login identifier
   * @return {@code true} if at least one session exists
   */
  public boolean checkSessionIdExistOrNot(String loginId) {
    return loginIdToSessionIds.containsKey(loginId);
  }

  /**
   * Retrieves the loginId associated with a WebSocket sessionId.
   *
   * @param sessionId the WebSocket session identifier
   * @return an {@link Optional} containing the loginId if found
   */
  public Optional<String> getLoginIdBySessionId(String sessionId) {
    Optional<String> loginId =
        Optional.ofNullable(sessionIdToLoginId.get(sessionId));

    logger.debug(
        "Lookup loginId by sessionId={} -> {}",
        sessionId,
        loginId.orElse("null")
    );

    return loginId;
  }

  /**
   * Checks whether the registry has any active sessions.
   *
   * @return {@code true} if no sessions exist
   */
  public boolean isEmpty() {
    return loginIdToSessionIds.isEmpty();
  }

  /**
   * Retrieves all loginIds that currently have active sessions.
   *
   * @return an unmodifiable set of loginIds
   */
  public Set<String> getAllLoginIds() {
    return Collections.unmodifiableSet(loginIdToSessionIds.keySet());
  }

  /**
   * Checks whether a loginId has at least one active session.
   *
   * @param loginId the user login identifier
   * @return {@code true} if active sessions exist
   */
  public boolean hasActiveSessions(String loginId) {
    Set<String> sessions = loginIdToSessionIds.get(loginId);
    return sessions != null && !sessions.isEmpty();
  }

  /**
   * Increments the log subscription count for a loginId.
   *
   * @param loginId the user login identifier
   */
  public void onLogSubscribe(String loginId) {
    logSubscribers.merge(loginId, Literal.ONE_VALUE, Integer::sum);

    logger.debug(
        "Log subscribed | loginId={} | subscriberCount={}",
        loginId,
        logSubscribers.get(loginId)
    );
  }

  /**
   * Decrements the log subscription count for a loginId.
   *
   * <p>If the count reaches zero, the loginId
   * is removed from the subscriber registry.
   *
   * @param loginId the user login identifier
   */
  public void onLogUnsubscribe(String loginId) {
    logSubscribers.computeIfPresent(
        loginId,
        (k, v) -> v > Literal.ONE_VALUE ? v - Literal.ONE_VALUE : null
    );

    logger.debug(
        "Log unsubscribed | loginId={} | remainingSubscribers={}",
        loginId,
        logSubscribers.get(loginId)
    );
  }

  /**
   * Checks whether any user currently has log subscriptions.
   *
   * @return {@code true} if at least one log subscriber exists
   */
  public boolean hasLogSubscribers() {
    return !logSubscribers.isEmpty();
  }

  /**
   * Checks whether a specific loginId has active log subscriptions.
   *
   * @param loginId the user login identifier
   * @return {@code true} if the user has log subscribers
   */
  public boolean hasLogSubscribers(String loginId) {
    return logSubscribers.containsKey(loginId);
  }

  /**
   * Retrieves all loginIds that currently have log subscriptions.
   *
   * @return an unmodifiable set of loginIds
   */
  public Set<String> getLogSubscriberLoginIds() {
    return Collections.unmodifiableSet(logSubscribers.keySet());
  }
}
