package com.tiltedev.springmvc.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tiltedev.springmvc.model.projection.AppUser;
import com.tiltedev.springmvc.model.projection.UserAccess;
import com.tiltedev.springmvc.security.GatewayHeaders;
import com.tiltedev.springmvc.security.GatewayUser;
import com.tiltedev.springmvc.security.Permission;
import com.tiltedev.springmvc.service.AuthService;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class GatewayAuthenticationFilterTest {

  private final GatewayHeaders gatewayHeaders = mock(GatewayHeaders.class);
  private final AuthService authService = mock(AuthService.class);
  private final GatewayAuthenticationFilter filter =
      new GatewayAuthenticationFilter(gatewayHeaders, authService);
  private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/me");
  private final MockHttpServletResponse response = new MockHttpServletResponse();

  private final AtomicReference<Authentication> seen = new AtomicReference<>();

  private void run() throws Exception {
    filter.doFilter(
        request,
        response,
        (req, res) -> seen.set(SecurityContextHolder.getContext().getAuthentication()));
  }

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  private GatewayUser user(String id) {
    return new GatewayUser(id, null, null, id, null, Set.of("ADMIN"));
  }

  @Test
  void knownUserGetsAuthoritiesFromItsPermissions() throws Exception {
    var gateway = user("alice");
    var alice =
        new AppUser(
            gateway,
            Set.of(Permission.DESTINATION_READ, Permission.PERMISSIONS_MANAGE),
            Set.of(1L));
    when(gatewayHeaders.read(any())).thenReturn(Optional.of(gateway));
    when(authService.findAccess("alice"))
        .thenReturn(Optional.of(new UserAccess(alice.permissions(), alice.locationIds())));

    run();

    var auth = seen.get();
    assertThat(auth.isAuthenticated()).isTrue();
    assertThat(auth.getPrincipal()).isEqualTo(alice);
    assertThat(auth.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder("DESTINATION_READ", "PERMISSIONS_MANAGE");
  }

  @Test
  void userWithNoPermissionsIsAuthenticatedWithNoAuthorities() throws Exception {
    when(gatewayHeaders.read(any())).thenReturn(Optional.of(user("dave")));
    when(authService.findAccess("dave"))
        .thenReturn(Optional.of(new UserAccess(Set.of(), Set.of())));

    run();

    assertThat(seen.get().isAuthenticated()).isTrue();
    assertThat(seen.get().getAuthorities()).isEmpty();
  }

  @Test
  void noHeadersMeanNoAuthenticationButRequestContinues() throws Exception {
    when(gatewayHeaders.read(any())).thenReturn(Optional.empty());

    run();

    assertThat(seen.get()).isNull();
  }

  @Test
  void unknownUserMeansNoAuthentication() throws Exception {
    when(gatewayHeaders.read(any())).thenReturn(Optional.of(user("mallory")));
    when(authService.findAccess("mallory")).thenReturn(Optional.empty());

    run();

    assertThat(seen.get()).isNull();
  }
}
