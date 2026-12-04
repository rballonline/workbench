package com.tiltedev.springreactive.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class SimulatedCardReader implements CardReader {

  private final String cardId;

  public SimulatedCardReader(@Value("${app.auth.simulated-card-id:}") String cardId) {
    this.cardId = cardId;
  }

  @Override
  public Mono<String> readCardId(ServerWebExchange exchange) {
    return cardId.isBlank() ? Mono.empty() : Mono.just(cardId);
  }
}
