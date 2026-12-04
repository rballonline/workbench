package com.tiltedev.springreactive.controller;

import com.tiltedev.springreactive.dto.request.SetPermissionsRequest;
import com.tiltedev.springreactive.dto.request.SetRolesRequest;
import com.tiltedev.springreactive.dto.response.AdminRoleResponse;
import com.tiltedev.springreactive.dto.response.AdminUserResponse;
import com.tiltedev.springreactive.exception.ApiBadRequestException;
import com.tiltedev.springreactive.security.AccessService;
import com.tiltedev.springreactive.security.AppUser;
import com.tiltedev.springreactive.security.Permission;
import com.tiltedev.springreactive.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@RequirePermission(permission = Permission.PERMISSIONS_MANAGE)
public class AdminAccessController {

  private final AccessService accessService;

  @GetMapping("/users")
  public Flux<AdminUserResponse> users() {
    return accessService.listUsers();
  }

  @GetMapping("/roles")
  public Flux<AdminRoleResponse> roles() {
    return accessService.listRoles();
  }

  @PutMapping("/users/{cardId}/roles")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Mono<Void> setUserRoles(
      @PathVariable String cardId,
      @RequestBody @Valid SetRolesRequest request,
      @AuthenticationPrincipal AppUser caller) {
    if (caller.id().equals(cardId)) {
      return Mono.error(
          new ApiBadRequestException("/api/admin/users", "You cannot change your own roles"));
    }
    return accessService.setUserRoles(cardId, request.roles());
  }

  @PutMapping("/roles/{role}/permissions")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Mono<Void> setRolePermissions(
      @PathVariable String role, @RequestBody @Valid SetPermissionsRequest request) {
    return accessService.setRolePermissions(role, request.permissions());
  }
}
