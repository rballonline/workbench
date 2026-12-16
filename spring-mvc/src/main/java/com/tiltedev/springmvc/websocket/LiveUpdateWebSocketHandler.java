package com.tiltedev.springmvc.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tiltedev.springmvc.model.event.DestinationEvent;
import com.tiltedev.springmvc.service.IssService;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Slf4j
@Component
@RequiredArgsConstructor
public class LiveUpdateWebSocketHandler extends TextWebSocketHandler {

  private static final int SEND_TIME_LIMIT_MS = 5000;
  private static final int BUFFER_SIZE_LIMIT = 512 * 1024;

  private final IssService issService;
  private final ObjectMapper objectMapper;

  private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    log.debug("WebSocket connected: {}", session.getId());
    sessions.add(
        new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT));
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    log.debug("WebSocket closed: {}", session.getId());
    sessions.removeIf(s -> s.getId().equals(session.getId()));
  }

  @EventListener
  public void onDestinationEvent(DestinationEvent event) {
    broadcast(event);
  }

  @Scheduled(fixedDelayString = "${app.iss.poll-interval:30s}")
  public void pushIssPosition() {
    if (sessions.isEmpty()) {
      return;
    }
    try {
      broadcast(issService.getCurrentPosition());
    } catch (RuntimeException e) {
      log.warn("ISS position fetch failed: {}", e.getMessage());
    }
  }

  private void broadcast(Object value) {
    if (sessions.isEmpty()) {
      return;
    }
    String json;
    try {
      json = objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      log.error("Failed to serialize WebSocket payload: {}", e.getMessage());
      return;
    }
    var message = new TextMessage(json);
    for (var session : sessions) {
      try {
        if (session.isOpen()) {
          session.sendMessage(message);
        }
      } catch (IOException | RuntimeException e) {
        log.debug("WebSocket send failed for {}: {}", session.getId(), e.getMessage());
      }
    }
  }
}
