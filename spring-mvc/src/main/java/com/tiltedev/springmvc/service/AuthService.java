package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.exception.ApiBadRequestException;
import com.tiltedev.springmvc.exception.ApiNotFoundException;
import com.tiltedev.springmvc.model.projection.UserAccess;
import com.tiltedev.springmvc.model.response.AdminRoleResponse;
import com.tiltedev.springmvc.model.response.AdminUserResponse;
import com.tiltedev.springmvc.model.response.LocationResponse;
import com.tiltedev.springmvc.repository.AuthRepository;
import com.tiltedev.springmvc.security.Permission;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

  static final String ADMIN_ROLE = "ADMIN";

  private final AuthRepository authRepository;

  public Optional<UserAccess> findAccess(String userId) {
    if (!authRepository.userExists(userId)) {
      return Optional.empty();
    }
    var roles = authRepository.findRoles(userId);
    var permissions =
        roles.isEmpty()
            ? Set.<Permission>of()
            : toPermissions(authRepository.findPermissions(roles));
    return Optional.of(new UserAccess(permissions, authRepository.findLocationIds(userId)));
  }

  public List<AdminUserResponse> listUsers() {
    var rolesByUser = authRepository.findRolesByUser();
    var locationIdsByUser = authRepository.findLocationIdsByUser();
    var locations = authRepository.findLocations();
    return authRepository.findUserNames().entrySet().stream()
        .map(
            u ->
                new AdminUserResponse(
                    u.getKey(),
                    u.getValue(),
                    rolesByUser.getOrDefault(u.getKey(), Set.of()),
                    locationIdsByUser.getOrDefault(u.getKey(), Set.of()).stream()
                        .map(id -> new LocationResponse(id, locations.get(id)))
                        .collect(Collectors.toUnmodifiableSet())))
        .toList();
  }

  public List<AdminRoleResponse> listRoles() {
    var permissionsByRole = authRepository.findPermissionsByRole();
    return authRepository.findRoleNames().stream()
        .map(
            r ->
                new AdminRoleResponse(
                    r, toPermissions(permissionsByRole.getOrDefault(r, Set.of()))))
        .toList();
  }

  public List<LocationResponse> listLocations() {
    return authRepository.findLocations().entrySet().stream()
        .map(e -> new LocationResponse(e.getKey(), e.getValue()))
        .toList();
  }

  @Transactional
  public void setUserRoles(String cardId, Set<String> roles) {
    requireUser(cardId);
    requireKnownRoles(roles);
    authRepository.replaceUserRoles(cardId, roles);
  }

  @Transactional
  public void setUserLocations(String cardId, Set<Long> locationIds) {
    requireUser(cardId);
    if (!locationIds.isEmpty()
        && !authRepository.findExistingLocationIds(locationIds).containsAll(locationIds)) {
      throw new ApiBadRequestException("/api/admin/users", "Unknown location");
    }
    authRepository.replaceUserLocations(cardId, locationIds);
  }

  @Transactional
  public void setRolePermissions(String role, Set<Permission> permissions) {
    if (ADMIN_ROLE.equals(role) && !permissions.contains(Permission.PERMISSIONS_MANAGE)) {
      throw new ApiBadRequestException(
          "/api/admin/roles", "ADMIN must keep " + Permission.PERMISSIONS_MANAGE);
    }
    requireKnownRoles(Set.of(role));
    authRepository.replaceRolePermissions(
        role, permissions.stream().map(Permission::name).collect(Collectors.toSet()));
  }

  private void requireUser(String cardId) {
    if (!authRepository.userExists(cardId)) {
      throw new ApiNotFoundException("/api/admin/users", "Unknown user");
    }
  }

  private void requireKnownRoles(Set<String> roles) {
    if (roles.isEmpty()) {
      return;
    }
    if (!authRepository.findExistingRoles(roles).containsAll(roles)) {
      throw new ApiBadRequestException("/api/admin", "Unknown role");
    }
  }

  private Set<Permission> toPermissions(Collection<String> names) {
    return Arrays.stream(Permission.values())
        .filter(p -> names.contains(p.name()))
        .collect(Collectors.toUnmodifiableSet());
  }
}
