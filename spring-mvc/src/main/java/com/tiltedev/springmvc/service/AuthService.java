package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.exception.ApiBadRequestException;
import com.tiltedev.springmvc.exception.ApiNotFoundException;
import com.tiltedev.springmvc.model.entity.Location;
import com.tiltedev.springmvc.model.entity.Role;
import com.tiltedev.springmvc.model.entity.RolePermission;
import com.tiltedev.springmvc.model.entity.User;
import com.tiltedev.springmvc.model.entity.UserLocation;
import com.tiltedev.springmvc.model.entity.UserRole;
import com.tiltedev.springmvc.model.projection.UserAccess;
import com.tiltedev.springmvc.model.response.AdminRoleResponse;
import com.tiltedev.springmvc.model.response.AdminUserResponse;
import com.tiltedev.springmvc.model.response.LocationResponse;
import com.tiltedev.springmvc.repository.LocationRepository;
import com.tiltedev.springmvc.repository.RoleRepository;
import com.tiltedev.springmvc.repository.UserRepository;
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

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final LocationRepository locationRepository;

  public Optional<UserAccess> findAccess(String userId) {
    return userRepository
        .findById(userId)
        .map(
            u -> {
              var roleNames = u.getRoles().stream().map(UserRole::roleName).toList();
              var permissions =
                  roleNames.isEmpty()
                      ? Set.<Permission>of()
                      : toPermissions(
                          roleRepository.findAllById(roleNames).stream()
                              .flatMap(r -> r.getPermissions().stream())
                              .map(RolePermission::permission)
                              .toList());
              return new UserAccess(permissions, locationIds(u));
            });
  }

  public List<AdminUserResponse> listUsers() {
    var locations =
        locationRepository.findAll().stream().collect(Collectors.toMap(Location::getId, l -> l));
    return userRepository.findAllByOrderByNameAsc().stream()
        .map(
            u ->
                new AdminUserResponse(
                    u.getCardId(),
                    u.getName(),
                    u.getRoles().stream()
                        .map(UserRole::roleName)
                        .collect(Collectors.toUnmodifiableSet()),
                    locationIds(u).stream()
                        .map(locations::get)
                        .map(l -> new LocationResponse(l.getId(), l.getName()))
                        .collect(Collectors.toUnmodifiableSet())))
        .toList();
  }

  public List<AdminRoleResponse> listRoles() {
    return roleRepository.findAllByOrderByNameAsc().stream()
        .map(r -> new AdminRoleResponse(r.getName(), toPermissions(permissionNames(r))))
        .toList();
  }

  public List<LocationResponse> listLocations() {
    return locationRepository.findAllByOrderByNameAsc().stream()
        .map(l -> new LocationResponse(l.getId(), l.getName()))
        .toList();
  }

  @Transactional
  public void setUserRoles(String cardId, Set<String> roles) {
    var user = requireUser(cardId);
    requireKnownRoles(roles);
    user.setRoles(roles.stream().map(UserRole::new).collect(Collectors.toSet()));
    userRepository.save(user);
  }

  @Transactional
  public void setUserLocations(String cardId, Set<Long> locationIds) {
    var user = requireUser(cardId);
    if (locationRepository.findAllById(locationIds).size() != locationIds.size()) {
      throw new ApiBadRequestException("/api/admin/users", "Unknown location");
    }
    user.setLocations(locationIds.stream().map(UserLocation::new).collect(Collectors.toSet()));
    userRepository.save(user);
  }

  @Transactional
  public void setRolePermissions(String role, Set<Permission> permissions) {
    if (ADMIN_ROLE.equals(role) && !permissions.contains(Permission.PERMISSIONS_MANAGE)) {
      throw new ApiBadRequestException(
          "/api/admin/roles", "ADMIN must keep " + Permission.PERMISSIONS_MANAGE);
    }
    var entity =
        roleRepository
            .findById(role)
            .orElseThrow(() -> new ApiBadRequestException("/api/admin", "Unknown role"));
    entity.setPermissions(
        permissions.stream().map(p -> new RolePermission(p.name())).collect(Collectors.toSet()));
    roleRepository.save(entity);
  }

  private User requireUser(String cardId) {
    return userRepository
        .findById(cardId)
        .orElseThrow(() -> new ApiNotFoundException("/api/admin/users", "Unknown user"));
  }

  private void requireKnownRoles(Set<String> roles) {
    if (roleRepository.findAllById(roles).size() != roles.size()) {
      throw new ApiBadRequestException("/api/admin", "Unknown role");
    }
  }

  private static Set<Long> locationIds(User u) {
    return u.getLocations().stream()
        .map(UserLocation::locationId)
        .collect(Collectors.toUnmodifiableSet());
  }

  private static List<String> permissionNames(Role r) {
    return r.getPermissions().stream().map(RolePermission::permission).toList();
  }

  private Set<Permission> toPermissions(Collection<String> names) {
    return Arrays.stream(Permission.values())
        .filter(p -> names.contains(p.name()))
        .collect(Collectors.toUnmodifiableSet());
  }
}
