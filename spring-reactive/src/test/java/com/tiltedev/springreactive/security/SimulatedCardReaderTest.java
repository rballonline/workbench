package com.tiltedev.springreactive.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.test.StepVerifier;

class SimulatedCardReaderTest {

  private final MockServerWebExchange exchange =
      MockServerWebExchange.from(MockServerHttpRequest.get("/api/me"));

  @Test
  void returnsConfiguredCardId() {
    StepVerifier.create(new SimulatedCardReader("bob").readCardId(exchange))
        .expectNext("bob")
        .verifyComplete();
  }

  @Test
  void blankMeansNoCard() {
    StepVerifier.create(new SimulatedCardReader("").readCardId(exchange)).verifyComplete();
  }
}
