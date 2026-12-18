package com.tiltedev.springreactive.controller;

import com.tiltedev.springreactive.exception.ApiBadRequestException;
import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.model.request.SetLocationsRequest;
import com.tiltedev.springreactive.model.request.SetPermissionsRequest;
import com.tiltedev.springreactive.model.request.SetRolesRequest;
import com.tiltedev.springreactive.model.response.AdminRoleResponse;
import com.tiltedev.springreactive.model.response.AdminUserResponse;
import com.tiltedev.springreactive.model.response.LocationResponse;
import com.tiltedev.springreactive.security.Permission;
import com.tiltedev.springreactive.security.RequirePermission;
import com.tiltedev.springreactive.service.AuthService;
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

  private final AuthService authService;

  @GetMapping("/users")
  public Flux<AdminUserResponse> users() {
    return authService.listUsers();
  }

  @GetMapping("/roles")
  public Flux<AdminRoleResponse> roles() {
    return authService.listRoles();
  }

  @GetMapping("/locations")
  public Flux<LocationResponse> locations() {
    return authService.listLocations();
  }

  @PutMapping("/users/{cardId}/locations")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Mono<Void> setUserLocations(
      @PathVariable String cardId, @RequestBody @Valid SetLocationsRequest request) {
    return authService.setUserLocations(cardId, request.locationIds());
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
    return authService.setUserRoles(cardId, request.roles());
  }

  @PutMapping("/roles/{role}/permissions")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Mono<Void> setRolePermissions(
      @PathVariable String role, @RequestBody @Valid SetPermissionsRequest request) {
    return authService.setRolePermissions(role, request.permissions());
  }
}
