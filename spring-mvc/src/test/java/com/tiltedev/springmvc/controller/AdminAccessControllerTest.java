package com.tiltedev.springmvc.controller;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.tiltedev.springmvc.exception.ApiBadRequestException;
import com.tiltedev.springmvc.model.projection.AppUser;
import com.tiltedev.springmvc.model.request.SetRolesRequest;
import com.tiltedev.springmvc.security.GatewayUser;
import com.tiltedev.springmvc.service.AccessService;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AdminAccessControllerTest {

  private final AccessService accessService = mock(AccessService.class);
  private final AdminAccessController controller = new AdminAccessController(accessService);
  private final AppUser alice =
      new AppUser(new GatewayUser("alice", null, null, "Alice", null, Set.of("ADMIN")), Set.of());

  @Test
  void callerCannotChangeOwnRoles() {
    assertThatThrownBy(
            () -> controller.setUserRoles("alice", new SetRolesRequest(Set.of("VIEWER")), alice))
        .isInstanceOf(ApiBadRequestException.class);
    verifyNoInteractions(accessService);
  }

  @Test
  void callerCanChangeSomeoneElsesRoles() {
    controller.setUserRoles("bob", new SetRolesRequest(Set.of("EDITOR")), alice);

    verify(accessService).setUserRoles("bob", Set.of("EDITOR"));
  }
}
