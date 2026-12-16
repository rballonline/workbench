package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.exception.ApiBadRequestException;
import com.tiltedev.springmvc.model.projection.AppUser;
import com.tiltedev.springmvc.model.request.SetPermissionsRequest;
import com.tiltedev.springmvc.model.request.SetRolesRequest;
import com.tiltedev.springmvc.model.response.AdminRoleResponse;
import com.tiltedev.springmvc.model.response.AdminUserResponse;
import com.tiltedev.springmvc.security.Permission;
import com.tiltedev.springmvc.security.RequirePermission;
import com.tiltedev.springmvc.service.AccessService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@RequirePermission(permission = Permission.PERMISSIONS_MANAGE)
public class AdminAccessController {

  private final AccessService accessService;

  @GetMapping("/users")
  public List<AdminUserResponse> users() {
    return accessService.listUsers();
  }

  @GetMapping("/roles")
  public List<AdminRoleResponse> roles() {
    return accessService.listRoles();
  }

  @PutMapping("/users/{cardId}/roles")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void setUserRoles(
      @PathVariable String cardId,
      @RequestBody @Valid SetRolesRequest request,
      @AuthenticationPrincipal AppUser caller) {
    if (caller.id().equals(cardId)) {
      throw new ApiBadRequestException("/api/admin/users", "You cannot change your own roles");
    }
    accessService.setUserRoles(cardId, request.roles());
  }

  @PutMapping("/roles/{role}/permissions")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void setRolePermissions(
      @PathVariable String role, @RequestBody @Valid SetPermissionsRequest request) {
    accessService.setRolePermissions(role, request.permissions());
  }
}
