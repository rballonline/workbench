package com.tiltedev.springreactive.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.security.GatewayHeaders;
import com.tiltedev.springreactive.security.GatewayUser;
import com.tiltedev.springreactive.security.Permission;
import com.tiltedev.springreactive.service.AccessService;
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
  private final AccessService accessService = mock(AccessService.class);
  private final GatewayAuthenticationFilter filter =
      new GatewayAuthenticationFilter(gatewayHeaders, accessService);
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
        new AppUser(gateway, Set.of(Permission.DESTINATION_READ, Permission.PERMISSIONS_MANAGE));
    when(gatewayHeaders.read(exchange)).thenReturn(Optional.of(gateway));
    when(accessService.findPermissions("alice")).thenReturn(Mono.just(alice.permissions()));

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
    when(accessService.findPermissions("dave")).thenReturn(Mono.just(Set.of()));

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
    when(accessService.findPermissions("mallory")).thenReturn(Mono.empty());

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    assertThat(seen.get()).isNull();
  }
}
