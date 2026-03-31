package com.msk.user.config.websocketconfig;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import lombok.Getter;

/**
 * WebSocket Log event.
 *
 * @author Kousik Manik
 */
@Getter
public class WebSocketLogEvent {

  private String timestamp;
  private String level;
  private String logger;
  private String thread;
  private String message;
  private Map<String, String> mdc;

  /**
   * Constructor.
   */
  public WebSocketLogEvent(
      long timestamp,
      String level,
      String logger,
      String thread,
      String message,
      Map<String, String> mdc
  ) {
    this.timestamp = DateTimeFormatter
        .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(timestamp));

    this.level = level;
    this.logger = logger;
    this.thread = thread;
    this.message = message;
    this.mdc = mdc;
  }

}
