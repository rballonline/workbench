package com.tiltedev.springreactive.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.test.StepVerifier;

class HeaderCardReaderTest {

  private final HeaderCardReader reader = new HeaderCardReader("X-Card-Id");

  private MockServerWebExchange exchange(String header, String value) {
    var request = MockServerHttpRequest.get("/api/me");
    return MockServerWebExchange.from(header == null ? request : request.header(header, value));
  }

  @Test
  void readsCardIdFromHeader() {
    StepVerifier.create(reader.readCardId(exchange("X-Card-Id", " bob ")))
        .expectNext("bob")
        .verifyComplete();
  }

  @Test
  void headerNameIsCaseInsensitive() {
    StepVerifier.create(reader.readCardId(exchange("x-card-id", "bob")))
        .expectNext("bob")
        .verifyComplete();
  }

  @Test
  void missingHeaderMeansNoCard() {
    StepVerifier.create(reader.readCardId(exchange(null, null))).verifyComplete();
  }

  @Test
  void blankHeaderMeansNoCard() {
    StepVerifier.create(reader.readCardId(exchange("X-Card-Id", " "))).verifyComplete();
  }

  @Test
  void headerNameIsConfigurable() {
    StepVerifier.create(new HeaderCardReader("X-User").readCardId(exchange("X-User", "alice")))
        .expectNext("alice")
        .verifyComplete();
  }
}
