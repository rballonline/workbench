package com.tiltedev.springreactive.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiltedev.springreactive.AbstractIntegrationTest;
import com.tiltedev.springreactive.service.AccessService;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.test.StepVerifier;

@AutoConfigureWebTestClient
class AccessControlIntegrationTest extends AbstractIntegrationTest {

  static final AtomicReference<String> CARD = new AtomicReference<>();

  @TestConfiguration
  static class SwitchableUser {
    @Bean
    @Primary
    GatewayHeaders switchableGatewayHeaders() {
      return new GatewayHeaders("a", "b", "c", "d", "e", "f") {
        @Override
        public Optional<GatewayUser> read(ServerWebExchange exchange) {
          return Optional.ofNullable(CARD.get())
              .map(id -> new GatewayUser(id, null, null, id, null, Set.of("VIEWER")));
        }
      };
    }
  }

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
  void noUserIs401() {
    get(null, "/api/me").expectStatus().isUnauthorized();
  }

  @Test
  void unknownUserIs401() {
    get("mallory", "/api/me").expectStatus().isUnauthorized();
  }

  @Test
  void meReturnsHeaderRolesAndDatabasePermissions() {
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
  void findPermissionsResolvesThroughTheUsersRoles() {
    assertThat(accessService.findPermissions("carol").block())
        .containsExactlyInAnyOrder(Permission.DESTINATION_READ, Permission.DESTINATION_WRITE);
  }

  @Test
  void findPermissionsIsEmptyForUnknownUser() {
    assertThat(accessService.findPermissions("mallory").block()).isNull();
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
