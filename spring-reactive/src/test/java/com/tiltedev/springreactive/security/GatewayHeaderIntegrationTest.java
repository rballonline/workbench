package com.tiltedev.springreactive.security;

import com.tiltedev.springreactive.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

@AutoConfigureWebTestClient
class GatewayHeaderIntegrationTest extends AbstractIntegrationTest {

  @Autowired WebTestClient client;

  @Test
  void cardIdHeaderAuthenticatesTheRequest() {
    client
        .get()
        .uri("/api/me")
        .header("X-Card-Id", "bob")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.id")
        .isEqualTo("bob");
  }

  @Test
  void noHeaderIs401() {
    client.get().uri("/api/me").exchange().expectStatus().isUnauthorized();
  }

  @Test
  void unknownCardInHeaderIs401() {
    client
        .get()
        .uri("/api/me")
        .header("X-Card-Id", "mallory")
        .exchange()
        .expectStatus()
        .isUnauthorized();
  }

  @Test
  void headerCannotGrantMorePermissionsThanTheDatabase() {
    client
        .get()
        .uri("/api/admin/users")
        .header("X-Card-Id", "bob")
        .header("roles", "ADMIN")
        .exchange()
        .expectStatus()
        .isForbidden();
  }
}
