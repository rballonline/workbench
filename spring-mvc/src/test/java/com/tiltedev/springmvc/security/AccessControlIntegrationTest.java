package com.tiltedev.springmvc.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tiltedev.springmvc.AbstractIntegrationTest;
import com.tiltedev.springmvc.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@AutoConfigureMockMvc
class AccessControlIntegrationTest extends AbstractIntegrationTest {

  static final AtomicReference<String> CARD = new AtomicReference<>();

  @TestConfiguration
  static class SwitchableUser {
    @Bean
    @Primary
    GatewayHeaders switchableGatewayHeaders() {
      return new GatewayHeaders("a", "b", "c", "d", "e", "f", new ObjectMapper()) {
        @Override
        public Optional<GatewayUser> read(HttpServletRequest request) {
          return Optional.ofNullable(CARD.get())
              .map(id -> new GatewayUser(id, null, null, id, null, Set.of("VIEWER")));
        }
      };
    }
  }

  @Autowired MockMvc mvc;
  @Autowired AuthService authService;
  @Autowired JdbcClient db;

  @BeforeEach
  void resetState() {
    CARD.set(null);
    authService.setRolePermissions("VIEWER", Set.of(Permission.DESTINATION_READ));
    authService.setUserRoles("bob", Set.of("VIEWER"));
    authService.setUserLocations("alice", Set.of(1L, 2L, 3L));
    authService.setUserLocations("carol", Set.of(1L));
    db.sql("DELETE FROM destinations").update();
    db.sql("INSERT IGNORE INTO countries (code, name) VALUES ('FR', 'France')").update();
  }

  private static String destination(Long locationId) {
    return "{\"cityName\":\"Paris\",\"countryCode\":\"FR\",\"latitude\":48.8,"
        + "\"longitude\":2.3,\"addedBy\":\"carol\""
        + (locationId == null ? "" : ",\"locationId\":" + locationId)
        + "}";
  }

  private void insertDestination(long id, Long locationId) {
    db.sql(
            "INSERT INTO destinations (id, city_name, country_code, location_id) VALUES (:id, 'X', 'FR', :loc)")
        .param("id", id)
        .param("loc", locationId)
        .update();
  }

  private ResultActions perform(String card, MockHttpServletRequestBuilder request)
      throws Exception {
    CARD.set(card);
    return mvc.perform(request);
  }

  private ResultActions getAs(String card, String path) throws Exception {
    return perform(card, get(path));
  }

  @Test
  void noCardIs401() throws Exception {
    getAs(null, "/api/me").andExpect(status().isUnauthorized());
  }

  @Test
  void unknownCardIs401() throws Exception {
    getAs("mallory", "/api/me").andExpect(status().isUnauthorized());
  }

  @Test
  void meReturnsRolesAndPermissionsFromTheDatabase() throws Exception {
    getAs("bob", "/api/me")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("bob"))
        .andExpect(jsonPath("$.roles[0]").value("VIEWER"))
        .andExpect(jsonPath("$.permissions[0]").value("DESTINATION_READ"));
  }

  @Test
  void adminCanOpenTheAdminScreenAndViewerCannot() throws Exception {
    getAs("alice", "/api/admin/users").andExpect(status().isOk());
    getAs("bob", "/api/admin/users").andExpect(status().isForbidden());
  }

  @Test
  void viewerCanReadButNotDeleteDestinations() throws Exception {
    getAs("bob", "/api/destinations").andExpect(status().isOk());
    perform("bob", delete("/api/destinations/1")).andExpect(status().isForbidden());
  }

  @Test
  void editorCanWriteButNotDelete() throws Exception {
    perform("carol", delete("/api/destinations/1")).andExpect(status().isForbidden());
    getAs("carol", "/api/admin/roles").andExpect(status().isForbidden());
  }

  @Test
  void adminCannotChangeOwnRoles() throws Exception {
    perform(
            "alice",
            put("/api/admin/users/alice/roles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roles\":[\"VIEWER\"]}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void permissionChangesApplyOnTheNextRequest() throws Exception {
    getAs("bob", "/api/admin/roles").andExpect(status().isForbidden());

    perform(
            "alice",
            put("/api/admin/users/bob/roles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roles\":[\"ADMIN\"]}"))
        .andExpect(status().isNoContent());

    getAs("bob", "/api/admin/roles").andExpect(status().isOk());
  }

  @Test
  void adminRoleCannotLosePermissionsManage() {
    assertThatThrownBy(
            () -> authService.setRolePermissions("ADMIN", Set.of(Permission.DESTINATION_READ)))
        .hasMessageContaining("PERMISSIONS_MANAGE");
  }

  @Test
  void unknownRoleIsRejected() {
    assertThatThrownBy(() -> authService.setUserRoles("bob", Set.of("NOPE"))).isNotNull();
  }

  @Test
  void unknownUserIsRejected() {
    assertThatThrownBy(() -> authService.setUserRoles("ghost", Set.of("VIEWER"))).isNotNull();
  }

  @Test
  void findAccessResolvesPermissionsAndLocations() {
    var access = authService.findAccess("carol").orElseThrow();
    assertThat(access.permissions())
        .containsExactlyInAnyOrder(Permission.DESTINATION_READ, Permission.DESTINATION_WRITE);
    assertThat(access.locationIds()).containsExactly(1L);
  }

  @Test
  void findAccessIsEmptyForUnknownUser() {
    assertThat(authService.findAccess("mallory")).isEmpty();
  }

  @Test
  void listingShowsSeededUsersAndRoles() {
    assertThat(authService.listUsers())
        .extracting(u -> u.id())
        .containsExactlyInAnyOrder("alice", "bob", "carol");
    assertThat(authService.listRoles())
        .extracting(r -> r.name())
        .containsExactlyInAnyOrder("ADMIN", "EDITOR", "VIEWER");
  }

  @Test
  void editorCanAddDestinationToAnAssignedLocation() throws Exception {
    perform(
            "carol",
            post("/api/destinations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(destination(1L)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.locationId").value(1));
  }

  @Test
  void editorCannotAddDestinationToAnUnassignedLocation() throws Exception {
    perform(
            "carol",
            post("/api/destinations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(destination(2L)))
        .andExpect(status().isForbidden());
  }

  @Test
  void destinationWithoutALocationIsNotRestricted() throws Exception {
    perform(
            "carol",
            post("/api/destinations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(destination(null)))
        .andExpect(status().isCreated());
  }

  @Test
  void deleteRequiresTheDestinationsLocation() throws Exception {
    authService.setUserLocations("alice", Set.of(1L));
    insertDestination(9001L, 2L);
    insertDestination(9002L, 1L);

    perform("alice", delete("/api/destinations/9001")).andExpect(status().isForbidden());
    perform("alice", delete("/api/destinations/9002")).andExpect(status().isNoContent());
  }

  @Test
  void adminCanAssignLocationsAndMeReflectsThem() throws Exception {
    perform(
            "alice",
            put("/api/admin/users/bob/locations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"locationIds\":[2,3]}"))
        .andExpect(status().isNoContent());

    getAs("bob", "/api/me").andExpect(jsonPath("$.locationIds", hasItems(2, 3)));
    assertThat(authService.listUsers())
        .filteredOn(u -> u.id().equals("bob"))
        .flatExtracting(u -> u.locations())
        .extracting(l -> l.name())
        .containsExactlyInAnyOrder("Asia", "Americas");
  }

  @Test
  void unknownLocationIsRejected() {
    assertThatThrownBy(() -> authService.setUserLocations("bob", Set.of(999L)))
        .hasMessageContaining("Unknown location");
  }

  @Test
  void nonAdminCannotAssignLocations() throws Exception {
    perform(
            "bob",
            put("/api/admin/users/bob/locations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"locationIds\":[1]}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminCanListLocations() throws Exception {
    getAs("alice", "/api/admin/locations")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(3));
  }
}
