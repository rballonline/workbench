package com.tiltedev.springreactive.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

class CardAuthenticationFilterTest {

  private final CardReader cardReader = mock(CardReader.class);
  private final AccessService accessService = mock(AccessService.class);
  private final CardAuthenticationFilter filter =
      new CardAuthenticationFilter(cardReader, accessService);
  private final MockServerWebExchange exchange =
      MockServerWebExchange.from(MockServerHttpRequest.get("/api/me"));

  private final AtomicReference<Authentication> seen = new AtomicReference<>();
  private final WebFilterChain chain =
      ex ->
          ReactiveSecurityContextHolder.getContext()
              .map(SecurityContext::getAuthentication)
              .doOnNext(seen::set)
              .then();

  @Test
  void knownCardGetsAuthoritiesFromItsPermissions() {
    var alice =
        new AppUser(
            "alice",
            "Alice",
            Set.of("ADMIN"),
            Set.of(Permission.DESTINATION_READ, Permission.PERMISSIONS_MANAGE));
    when(cardReader.readCardId(exchange)).thenReturn(Mono.just("alice"));
    when(accessService.findUser("alice")).thenReturn(Mono.just(alice));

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
    var nobody = new AppUser("dave", "Dave", Set.of(), Set.of());
    when(cardReader.readCardId(exchange)).thenReturn(Mono.just("dave"));
    when(accessService.findUser("dave")).thenReturn(Mono.just(nobody));

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    assertThat(seen.get().isAuthenticated()).isTrue();
    assertThat(seen.get().getAuthorities()).isEmpty();
  }

  @Test
  void noCardMeansNoAuthenticationButRequestContinues() {
    when(cardReader.readCardId(exchange)).thenReturn(Mono.empty());

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    assertThat(seen.get()).isNull();
  }

  @Test
  void unknownCardMeansNoAuthentication() {
    when(cardReader.readCardId(exchange)).thenReturn(Mono.just("mallory"));
    when(accessService.findUser("mallory")).thenReturn(Mono.empty());

    StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

    assertThat(seen.get()).isNull();
  }
}
