package com.tiltedev.springreactive.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.tiltedev.springreactive.exception.ApiBadRequestException;
import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.model.request.SetRolesRequest;
import com.tiltedev.springreactive.security.GatewayUser;
import com.tiltedev.springreactive.service.AccessService;
import java.util.Set;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class AdminAccessControllerTest {

  private final AccessService accessService = mock(AccessService.class);
  private final AdminAccessController controller = new AdminAccessController(accessService);
  private final AppUser alice =
      new AppUser(new GatewayUser("alice", null, null, "Alice", null, Set.of("ADMIN")), Set.of());

  @Test
  void callerCannotChangeOwnRoles() {
    StepVerifier.create(
            controller.setUserRoles("alice", new SetRolesRequest(Set.of("VIEWER")), alice))
        .expectError(ApiBadRequestException.class)
        .verify();
    verifyNoInteractions(accessService);
  }

  @Test
  void callerCanChangeSomeoneElsesRoles() {
    when(accessService.setUserRoles("bob", Set.of("EDITOR"))).thenReturn(Mono.empty());

    StepVerifier.create(
            controller.setUserRoles("bob", new SetRolesRequest(Set.of("EDITOR")), alice))
        .verifyComplete();
    verify(accessService).setUserRoles("bob", Set.of("EDITOR"));
  }
}
