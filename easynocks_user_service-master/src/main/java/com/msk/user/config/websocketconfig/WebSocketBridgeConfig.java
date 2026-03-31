package com.msk.user.config.websocketconfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * Make One Bridge Config For Websocket Log Transfer.
 *
 * @author Kousik Manik
 */
@Component
public class WebSocketBridgeConfig {

  private static final Logger log =
      LoggerFactory.getLogger(WebSocketBridgeConfig.class);

  /**
   * This Is An Bridge Config Method.
   */
  public WebSocketBridgeConfig(
      SimpMessagingTemplate template,
      UserSessionRegistry sessionRegistry
  ) {
    WebSocketLogbackAppender.setMessagingTemplate(template);
    WebSocketLogbackAppender.setSessionRegistry(sessionRegistry);
    log.info("WebSocketLogbackAppender successfully wired");
  }
}

