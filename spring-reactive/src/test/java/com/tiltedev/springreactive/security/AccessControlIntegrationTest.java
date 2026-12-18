package com.tiltedev.springreactive.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiltedev.springreactive.AbstractIntegrationTest;
import com.tiltedev.springreactive.service.AuthService;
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
import org.springframework.http.HttpMethod;
import org.springframework.r2dbc.core.DatabaseClient;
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
  @Autowired AuthService authService;
  @Autowired DatabaseClient db;

  @BeforeEach
  void resetState() {
    CARD.set(null);
    authService
        .setRolePermissions("VIEWER", Set.of(Permission.DESTINATION_READ))
        .then(authService.setUserRoles("bob", Set.of("VIEWER")))
        .then(authService.setUserLocations("alice", Set.of(1L, 2L, 3L)))
        .then(authService.setUserLocations("carol", Set.of(1L)))
        .then(db.sql("DELETE FROM destinations").then())
        .then(db.sql("INSERT IGNORE INTO countries (code, name) VALUES ('FR', 'France')").then())
        .block();
  }

  private static String destination(Long locationId) {
    return "{\"cityName\":\"Paris\",\"countryCode\":\"FR\",\"latitude\":48.8,"
        + "\"longitude\":2.3,\"addedBy\":\"carol\""
        + (locationId == null ? "" : ",\"locationId\":" + locationId)
        + "}";
  }

  private void insertDestination(long id, long locationId) {
    db.sql(
            "INSERT INTO destinations (id, city_name, country_code, location_id)"
                + " VALUES (:id, 'X', 'FR', :loc)")
        .bind("id", id)
        .bind("loc", locationId)
        .then()
        .block();
  }

  private WebTestClient.ResponseSpec send(
      String card, org.springframework.http.HttpMethod method, String path, String body) {
    CARD.set(card);
    var spec = client.method(method).uri(path).header("Content-Type", "application/json");
    return (body == null ? spec : spec.bodyValue(body)).exchange();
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
            authService.setRolePermissions("ADMIN", Set.of(Permission.DESTINATION_READ)))
        .expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("PERMISSIONS_MANAGE"))
        .verify();
  }

  @Test
  void unknownRoleIsRejected() {
    StepVerifier.create(authService.setUserRoles("bob", Set.of("NOPE"))).expectError().verify();
  }

  @Test
  void unknownUserIsRejected() {
    StepVerifier.create(authService.setUserRoles("ghost", Set.of("VIEWER"))).expectError().verify();
  }

  @Test
  void findAccessResolvesPermissionsAndLocations() {
    var access = authService.findAccess("carol").block();
    assertThat(access.permissions())
        .containsExactlyInAnyOrder(Permission.DESTINATION_READ, Permission.DESTINATION_WRITE);
    assertThat(access.locationIds()).containsExactly(1L);
  }

  @Test
  void findAccessIsEmptyForUnknownUser() {
    assertThat(authService.findAccess("mallory").block()).isNull();
  }

  @Test
  void listingShowsSeededUsersAndRoles() {
    assertThat(authService.listUsers().collectList().block())
        .extracting(u -> u.id())
        .containsExactlyInAnyOrder("alice", "bob", "carol");
    assertThat(authService.listRoles().collectList().block())
        .extracting(r -> r.name())
        .containsExactlyInAnyOrder("ADMIN", "EDITOR", "VIEWER");
  }

  @Test
  void editorCanAddDestinationToAnAssignedLocation() {
    send("carol", HttpMethod.POST, "/api/destinations", destination(1L))
        .expectStatus()
        .isCreated()
        .expectBody()
        .jsonPath("$.locationId")
        .isEqualTo(1);
  }

  @Test
  void editorCannotAddDestinationToAnUnassignedLocation() {
    send("carol", HttpMethod.POST, "/api/destinations", destination(2L))
        .expectStatus()
        .isForbidden();
  }

  @Test
  void destinationWithoutALocationIsNotRestricted() {
    send("carol", HttpMethod.POST, "/api/destinations", destination(null))
        .expectStatus()
        .isCreated();
  }

  @Test
  void deleteRequiresTheDestinationsLocation() {
    authService.setUserLocations("alice", Set.of(1L)).block();
    insertDestination(9001L, 2L);
    insertDestination(9002L, 1L);

    send("alice", HttpMethod.DELETE, "/api/destinations/9001", null).expectStatus().isForbidden();
    send("alice", HttpMethod.DELETE, "/api/destinations/9002", null).expectStatus().isNoContent();
  }

  @Test
  void adminCanAssignLocationsAndMeReflectsThem() {
    send("alice", HttpMethod.PUT, "/api/admin/users/bob/locations", "{\"locationIds\":[2,3]}")
        .expectStatus()
        .isNoContent();

    get("bob", "/api/me").expectBody().jsonPath("$.locationIds.length()").isEqualTo(2);
    assertThat(authService.listUsers().collectList().block())
        .filteredOn(u -> u.id().equals("bob"))
        .flatExtracting(u -> u.locations())
        .extracting(l -> l.name())
        .containsExactlyInAnyOrder("Asia", "Americas");
  }

  @Test
  void unknownLocationIsRejected() {
    StepVerifier.create(authService.setUserLocations("bob", Set.of(999L)))
        .expectErrorMessage("Unknown location")
        .verify();
  }

  @Test
  void nonAdminCannotAssignLocations() {
    send("bob", HttpMethod.PUT, "/api/admin/users/bob/locations", "{\"locationIds\":[1]}")
        .expectStatus()
        .isForbidden();
  }

  @Test
  void adminCanListLocations() {
    get("alice", "/api/admin/locations")
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.length()")
        .isEqualTo(3);
  }
}
