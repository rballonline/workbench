package com.tiltedev.springmvc.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

class CardAuthenticationFilterTest {

  private final CardReader cardReader = mock(CardReader.class);
  private final AccessService accessService = mock(AccessService.class);
  private final CardAuthenticationFilter filter =
      new CardAuthenticationFilter(cardReader, accessService);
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

  @Test
  void knownCardGetsAuthoritiesFromItsPermissions() throws Exception {
    var alice =
        new AppUser(
            "alice",
            "Alice",
            Set.of("ADMIN"),
            Set.of(Permission.DESTINATION_READ, Permission.PERMISSIONS_MANAGE));
    when(cardReader.readCardId(any())).thenReturn(Optional.of("alice"));
    when(accessService.findUser("alice")).thenReturn(Optional.of(alice));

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
    var nobody = new AppUser("dave", "Dave", Set.of(), Set.of());
    when(cardReader.readCardId(any())).thenReturn(Optional.of("dave"));
    when(accessService.findUser("dave")).thenReturn(Optional.of(nobody));

    run();

    assertThat(seen.get().isAuthenticated()).isTrue();
    assertThat(seen.get().getAuthorities()).isEmpty();
  }

  @Test
  void noCardMeansNoAuthenticationButRequestContinues() throws Exception {
    when(cardReader.readCardId(any())).thenReturn(Optional.empty());

    run();

    assertThat(seen.get()).isNull();
  }

  @Test
  void unknownCardMeansNoAuthentication() throws Exception {
    when(cardReader.readCardId(any())).thenReturn(Optional.of("mallory"));
    when(accessService.findUser("mallory")).thenReturn(Optional.empty());

    run();

    assertThat(seen.get()).isNull();
  }
}
