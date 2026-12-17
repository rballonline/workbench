package com.tiltedev.springmvc.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiltedev.springmvc.AbstractIntegrationTest;
import com.tiltedev.springmvc.service.AccessService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
  @Autowired AccessService accessService;

  @BeforeEach
  void resetState() {
    CARD.set(null);
    accessService.setRolePermissions("VIEWER", Set.of(Permission.DESTINATION_READ));
    accessService.setUserRoles("bob", Set.of("VIEWER"));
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
            () -> accessService.setRolePermissions("ADMIN", Set.of(Permission.DESTINATION_READ)))
        .hasMessageContaining("PERMISSIONS_MANAGE");
  }

  @Test
  void unknownRoleIsRejected() {
    assertThatThrownBy(() -> accessService.setUserRoles("bob", Set.of("NOPE"))).isNotNull();
  }

  @Test
  void unknownUserIsRejected() {
    assertThatThrownBy(() -> accessService.setUserRoles("ghost", Set.of("VIEWER"))).isNotNull();
  }

  @Test
  void findPermissionsResolvesThroughTheUsersRoles() {
    assertThat(accessService.findPermissions("carol").orElseThrow())
        .containsExactlyInAnyOrder(Permission.DESTINATION_READ, Permission.DESTINATION_WRITE);
  }

  @Test
  void findPermissionsIsEmptyForUnknownUser() {
    assertThat(accessService.findPermissions("mallory")).isEmpty();
  }

  @Test
  void listingShowsSeededUsersAndRoles() {
    assertThat(accessService.listUsers())
        .extracting(u -> u.id())
        .containsExactlyInAnyOrder("alice", "bob", "carol");
    assertThat(accessService.listRoles())
        .extracting(r -> r.name())
        .containsExactlyInAnyOrder("ADMIN", "EDITOR", "VIEWER");
  }
}
