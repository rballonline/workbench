package com.tiltedev.springreactive.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class HeaderCardReader implements CardReader {

  private final String header;

  public HeaderCardReader(@Value("${app.auth.card-id-header:X-Card-Id}") String header) {
    this.header = header;
  }

  @Override
  public Mono<String> readCardId(ServerWebExchange exchange) {
    var value = exchange.getRequest().getHeaders().getFirst(header);
    return value == null || value.isBlank() ? Mono.empty() : Mono.just(value.trim());
  }
}
