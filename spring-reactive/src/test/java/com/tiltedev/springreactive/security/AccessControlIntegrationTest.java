package com.tiltedev.springreactive.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ServerWebExchange;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "restcountries-api-key=test")
@Testcontainers
@AutoConfigureWebTestClient
@Tag("integration")
class AccessControlIntegrationTest {

  static final AtomicReference<String> CARD = new AtomicReference<>();

  @TestConfiguration
  static class SwitchableCard {
    @Bean
    @Primary
    CardReader switchableCardReader() {
      return (ServerWebExchange exchange) -> Mono.justOrEmpty(CARD.get());
    }
  }

  @Container @ServiceConnection static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Autowired WebTestClient client;
  @Autowired AccessService accessService;

  @BeforeEach
  void resetState() {
    CARD.set(null);
    accessService
        .setRolePermissions("VIEWER", Set.of(Permission.DESTINATION_READ))
        .then(accessService.setUserRoles("bob", Set.of("VIEWER")))
        .block();
  }

  private WebTestClient.ResponseSpec get(String card, String path) {
    CARD.set(card);
    return client.get().uri(path).exchange();
  }

  @Test
  void noCardIs401() {
    get(null, "/api/me").expectStatus().isUnauthorized();
  }

  @Test
  void unknownCardIs401() {
    get("mallory", "/api/me").expectStatus().isUnauthorized();
  }

  @Test
  void meReturnsRolesAndPermissionsFromTheDatabase() {
    get("bob", "/api/me")
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.id")
        .isEqualTo("bob")
        .jsonPath("$.roles[0]")
        .isEqualTo("VIEWER")
        .jsonPath("$.permissions[0]")
        .isEqualTo("DESTINATION_READ");
  }

  @Test
  void adminCanOpenTheAdminScreenAndViewerCannot() {
    get("alice", "/api/admin/users").expectStatus().isOk();
    get("bob", "/api/admin/users").expectStatus().isForbidden();
  }

  @Test
  void viewerCanReadButNotDeleteDestinations() {
    get("bob", "/api/destinations").expectStatus().isOk();
    CARD.set("bob");
    client.delete().uri("/api/destinations/1").exchange().expectStatus().isForbidden();
  }

  @Test
  void editorCanWriteButNotDelete() {
    CARD.set("carol");
    client.delete().uri("/api/destinations/1").exchange().expectStatus().isForbidden();
    get("carol", "/api/admin/roles").expectStatus().isForbidden();
  }

  @Test
  void adminCannotChangeOwnRoles() {
    CARD.set("alice");
    client
        .put()
        .uri("/api/admin/users/alice/roles")
        .bodyValue("{\"roles\":[\"VIEWER\"]}")
        .header("Content-Type", "application/json")
        .exchange()
        .expectStatus()
        .isBadRequest();
  }

  @Test
  void permissionChangesApplyOnTheNextRequest() {
    get("bob", "/api/admin/roles").expectStatus().isForbidden();

    CARD.set("alice");
    client
        .put()
        .uri("/api/admin/users/bob/roles")
        .bodyValue("{\"roles\":[\"ADMIN\"]}")
        .header("Content-Type", "application/json")
        .exchange()
        .expectStatus()
        .isNoContent();

    get("bob", "/api/admin/roles").expectStatus().isOk();
  }

  @Test
  void adminRoleCannotLosePermissionsManage() {
    StepVerifier.create(
            accessService.setRolePermissions("ADMIN", Set.of(Permission.DESTINATION_READ)))
        .expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("PERMISSIONS_MANAGE"))
        .verify();
  }

  @Test
  void unknownRoleIsRejected() {
    StepVerifier.create(accessService.setUserRoles("bob", Set.of("NOPE"))).expectError().verify();
  }

  @Test
  void unknownUserIsRejected() {
    StepVerifier.create(accessService.setUserRoles("ghost", Set.of("VIEWER")))
        .expectError()
        .verify();
  }

  @Test
  void findUserCollectsRolesAndPermissions() {
    var user = accessService.findUser("carol").block();

    assertThat(user.name()).isEqualTo("Carol Editor");
    assertThat(user.roles()).containsExactly("EDITOR");
    assertThat(user.permissions())
        .containsExactlyInAnyOrder(Permission.DESTINATION_READ, Permission.DESTINATION_WRITE);
  }

  @Test
  void listingShowsSeededUsersAndRoles() {
    assertThat(accessService.listUsers().collectList().block())
        .extracting(u -> u.id())
        .containsExactlyInAnyOrder("alice", "bob", "carol");
    assertThat(accessService.listRoles().collectList().block())
        .extracting(r -> r.name())
        .containsExactlyInAnyOrder("ADMIN", "EDITOR", "VIEWER");
  }
}
