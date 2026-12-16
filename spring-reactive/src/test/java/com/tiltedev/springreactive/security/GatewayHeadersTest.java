package com.tiltedev.springreactive.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

class GatewayHeadersTest {

  private final GatewayHeaders headers =
      new GatewayHeaders(
          "X-User-Id", "X-First-Name", "X-Last-Name", "X-Display-Name", "X-Email", "X-Roles");

  private MockServerWebExchange exchange(String... nameValuePairs) {
    var request = MockServerHttpRequest.get("/api/me");
    for (var i = 0; i < nameValuePairs.length; i += 2) {
      request.header(nameValuePairs[i], nameValuePairs[i + 1]);
    }
    return MockServerWebExchange.from(request);
  }

  @Test
  void readsEveryField() {
    var user =
        headers
            .read(
                exchange(
                    "X-User-Id", " bob ",
                    "X-First-Name", "Bob",
                    "X-Last-Name", "Viewer",
                    "X-Display-Name", "Bob V",
                    "x-email", "bob@example.com",
                    "X-Roles", "VIEWER, EDITOR,"))
            .orElseThrow();

    assertThat(user)
        .isEqualTo(
            new GatewayUser(
                "bob",
                "Bob",
                "Viewer",
                "Bob V",
                "bob@example.com",
                java.util.Set.of("VIEWER", "EDITOR")));
  }

  @Test
  void onlyUserIdIsRequired() {
    var user = headers.read(exchange("X-User-Id", "bob")).orElseThrow();

    assertThat(user.userId()).isEqualTo("bob");
    assertThat(user.email()).isNull();
    assertThat(user.roles()).isEmpty();
  }

  @Test
  void missingOrBlankUserIdMeansNoUser() {
    assertThat(headers.read(exchange())).isEmpty();
    assertThat(headers.read(exchange("X-User-Id", " "))).isEmpty();
  }

  @Test
  void headerNamesAreConfigurable() {
    var custom = new GatewayHeaders("user-id", "f", "l", "d", "e", "r");

    assertThat(custom.read(exchange("user-id", "alice")).orElseThrow().userId()).isEqualTo("alice");
  }
}
