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
  void userIdHeaderAuthenticatesTheRequest() {
    client
        .get()
        .uri("/api/me")
        .header("X-User-Id", "bob")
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
  void unknownUserInHeaderIs401() {
    client
        .get()
        .uri("/api/me")
        .header("X-User-Id", "mallory")
        .exchange()
        .expectStatus()
        .isUnauthorized();
  }

  @Test
  void headerCannotGrantMorePermissionsThanTheDatabase() {
    client
        .get()
        .uri("/api/admin/users")
        .header("X-User-Id", "bob")
        .header("X-Roles", "ADMIN")
        .exchange()
        .expectStatus()
        .isForbidden();
  }
}
