package com.tiltedev.springreactive.security;

import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

public interface CardReader {

  Mono<String> readCardId(ServerWebExchange exchange);
}
