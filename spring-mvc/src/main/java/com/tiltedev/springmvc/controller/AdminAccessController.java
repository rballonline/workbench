package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.exception.ApiBadRequestException;
import com.tiltedev.springmvc.model.projection.AppUser;
import com.tiltedev.springmvc.model.request.SetLocationsRequest;
import com.tiltedev.springmvc.model.request.SetPermissionsRequest;
import com.tiltedev.springmvc.model.request.SetRolesRequest;
import com.tiltedev.springmvc.model.response.AdminRoleResponse;
import com.tiltedev.springmvc.model.response.AdminUserResponse;
import com.tiltedev.springmvc.model.response.LocationResponse;
import com.tiltedev.springmvc.security.Permission;
import com.tiltedev.springmvc.security.RequirePermission;
import com.tiltedev.springmvc.service.AuthService;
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

  private final AuthService authService;

  @GetMapping("/users")
  public List<AdminUserResponse> users() {
    return authService.listUsers();
  }

  @GetMapping("/roles")
  public List<AdminRoleResponse> roles() {
    return authService.listRoles();
  }

  @GetMapping("/locations")
  public List<LocationResponse> locations() {
    return authService.listLocations();
  }

  @PutMapping("/users/{cardId}/locations")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void setUserLocations(
      @PathVariable String cardId, @RequestBody @Valid SetLocationsRequest request) {
    authService.setUserLocations(cardId, request.locationIds());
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
    authService.setUserRoles(cardId, request.roles());
  }

  @PutMapping("/roles/{role}/permissions")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void setRolePermissions(
      @PathVariable String role, @RequestBody @Valid SetPermissionsRequest request) {
    authService.setRolePermissions(role, request.permissions());
  }
}
