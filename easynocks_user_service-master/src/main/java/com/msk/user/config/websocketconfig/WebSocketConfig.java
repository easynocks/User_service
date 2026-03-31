package com.msk.user.config.websocketconfig;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

/**
 * This Is A WebSocket Configuration Class.
 *
 * @author Kousik Manik
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

  private final UserSessionChannelInterceptor userSessionChannelInterceptor;

  public WebSocketConfig(UserSessionChannelInterceptor userSessionChannelInterceptor) {
    this.userSessionChannelInterceptor = userSessionChannelInterceptor;
  }

  @Override
  public void configureMessageBroker(MessageBrokerRegistry config) {
    config.enableSimpleBroker("/topic", "/queue");
    config.setApplicationDestinationPrefixes("/app");
  }

  @Override
  public void registerStompEndpoints(StompEndpointRegistry registry) {
    // WebSocket endpoint: ws://localhost:8080/ws
    registry.addEndpoint("/easynoks")
        .setAllowedOriginPatterns("*")
        .withSockJS();
  }

  @Override
  public void configureClientInboundChannel(ChannelRegistration registration) {
    // Interceptor that catches CONNECT / DISCONNECT
    registration.interceptors(userSessionChannelInterceptor);
  }

  @Override
  public void configureWebSocketTransport(WebSocketTransportRegistration registry) {
    registry.setMessageSizeLimit(50 * 1024 * 1024);     // 50MB per message
    registry.setSendBufferSizeLimit(50 * 1024 * 1024);  // 50MB buffer
    registry.setSendTimeLimit(60 * 1000);               // 60 seconds for slow clients
  }



}
