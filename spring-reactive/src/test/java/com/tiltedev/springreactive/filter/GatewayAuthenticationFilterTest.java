package com.tiltedev.springreactive.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.model.projection.UserAccess;
import com.tiltedev.springreactive.security.GatewayHeaders;
import com.tiltedev.springreactive.security.GatewayUser;
import com.tiltedev.springreactive.security.Permission;
import com.tiltedev.springreactive.service.AuthService;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class GatewayAuthenticationFilterTest {

  private final GatewayHeaders gatewayHeaders = mock(GatewayHeaders.class);
  private final AuthService authService = mock(AuthService.class);
  private final GatewayAuthenticationFilter filter =
      new GatewayAuthenticationFilter(gatewayHeaders, authService);
  private final MockServerWebExchange exchange =
      MockServerWebExchange.from(MockServerHttpRequest.get("/api/me"));

  private final AtomicReference<Authentication> seen = new AtomicReference<>();
  private final WebFilterChain chain =
      ex ->
          ReactiveSecurityContextHolder.getContext()
              .map(SecurityContext::getAuthentication)
              .doOnNext(seen::set)
              .then();

  private GatewayUser user(String id) {
    return new GatewayUser(id, null, null, id, null, Set.of("ADMIN"));
  }

  @Test
  void knownUserGetsAuthoritiesFromItsPermissions() {
    var gateway = user("alice");
    var alice =
        new AppUser(
            gateway,
            Set.of(Permission.DESTINATION_READ, Permission.PERMISSIONS_MANAGE),
            Set.of(1L));
    when(gatewayHeaders.read(exchange)).thenReturn(Optional.of(gateway));
    when(authService.findAccess("alice"))
        .thenReturn(Mono.just(new UserAccess(alice.permissions(), alice.locationIds())));

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    var auth = seen.get();
    assertThat(auth.isAuthenticated()).isTrue();
    assertThat(auth.getPrincipal()).isEqualTo(alice);
    assertThat(auth.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder("DESTINATION_READ", "PERMISSIONS_MANAGE");
  }

  @Test
  void userWithNoPermissionsIsAuthenticatedWithNoAuthorities() {
    when(gatewayHeaders.read(exchange)).thenReturn(Optional.of(user("dave")));
    when(authService.findAccess("dave")).thenReturn(Mono.just(new UserAccess(Set.of(), Set.of())));

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    assertThat(seen.get().isAuthenticated()).isTrue();
    assertThat(seen.get().getAuthorities()).isEmpty();
  }

  @Test
  void noHeadersMeanNoAuthenticationButRequestContinues() {
    when(gatewayHeaders.read(exchange)).thenReturn(Optional.empty());

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    assertThat(seen.get()).isNull();
  }

  @Test
  void unknownUserMeansNoAuthentication() {
    when(gatewayHeaders.read(exchange)).thenReturn(Optional.of(user("mallory")));
    when(authService.findAccess("mallory")).thenReturn(Mono.empty());

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    assertThat(seen.get()).isNull();
  }
}
