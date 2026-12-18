package com.tiltedev.springreactive.service;

import com.tiltedev.springreactive.exception.ApiBadRequestException;
import com.tiltedev.springreactive.exception.ApiNotFoundException;
import com.tiltedev.springreactive.model.projection.UserAccess;
import com.tiltedev.springreactive.model.response.AdminRoleResponse;
import com.tiltedev.springreactive.model.response.AdminUserResponse;
import com.tiltedev.springreactive.model.response.LocationResponse;
import com.tiltedev.springreactive.repository.AuthRepository;
import com.tiltedev.springreactive.security.Permission;
import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AuthService {

  static final String ADMIN_ROLE = "ADMIN";

  private final AuthRepository authRepository;

  public Mono<UserAccess> findAccess(String userId) {
    return authRepository
        .userExists(userId)
        .filter(Boolean::booleanValue)
        .flatMap(
            exists ->
                Mono.zip(
                    authRepository
                        .findRoles(userId)
                        .collect(Collectors.toSet())
                        .flatMap(this::permissionsOf),
                    authRepository.findLocationIds(userId),
                    UserAccess::new));
  }

  public Flux<AdminUserResponse> listUsers() {
    return Mono.zip(
            authRepository.findUserNames(),
            authRepository.findRolesByUser(),
            authRepository.findLocationIdsByUser(),
            authRepository.findLocations())
        .flatMapMany(
            t ->
                Flux.fromIterable(t.getT1().entrySet())
                    .map(
                        u ->
                            new AdminUserResponse(
                                u.getKey(),
                                u.getValue(),
                                t.getT2().getOrDefault(u.getKey(), Set.of()),
                                t.getT3().getOrDefault(u.getKey(), Set.<Long>of()).stream()
                                    .map(id -> new LocationResponse(id, t.getT4().get(id)))
                                    .collect(Collectors.toUnmodifiableSet()))));
  }

  public Flux<AdminRoleResponse> listRoles() {
    return Mono.zip(
            authRepository.findRoleNames().collectList(), authRepository.findPermissionsByRole())
        .flatMapMany(
            t ->
                Flux.fromIterable(t.getT1())
                    .map(
                        r ->
                            new AdminRoleResponse(
                                r, toPermissions(t.getT2().getOrDefault(r, Set.of())))));
  }

  public Flux<LocationResponse> listLocations() {
    return authRepository
        .findLocations()
        .flatMapMany(m -> Flux.fromIterable(m.entrySet()))
        .map(e -> new LocationResponse(e.getKey(), e.getValue()));
  }

  @Transactional
  public Mono<Void> setUserRoles(String cardId, Set<String> roles) {
    return requireUser(cardId)
        .then(requireKnownRoles(roles))
        .then(authRepository.replaceUserRoles(cardId, roles));
  }

  @Transactional
  public Mono<Void> setUserLocations(String cardId, Set<Long> locationIds) {
    return requireUser(cardId)
        .then(requireKnownLocations(locationIds))
        .then(authRepository.replaceUserLocations(cardId, locationIds));
  }

  @Transactional
  public Mono<Void> setRolePermissions(String role, Set<Permission> permissions) {
    if (ADMIN_ROLE.equals(role) && !permissions.contains(Permission.PERMISSIONS_MANAGE)) {
      return Mono.error(
          new ApiBadRequestException(
              "/api/admin/roles", "ADMIN must keep " + Permission.PERMISSIONS_MANAGE));
    }
    return requireKnownRoles(Set.of(role))
        .then(
            authRepository.replaceRolePermissions(
                role, permissions.stream().map(Permission::name).collect(Collectors.toSet())));
  }

  private Mono<Void> requireUser(String cardId) {
    return authRepository
        .userExists(cardId)
        .filter(Boolean::booleanValue)
        .switchIfEmpty(Mono.error(new ApiNotFoundException("/api/admin/users", "Unknown user")))
        .then();
  }

  private Mono<Void> requireKnownRoles(Set<String> roles) {
    if (roles.isEmpty()) {
      return Mono.empty();
    }
    return authRepository
        .findExistingRoles(roles)
        .flatMap(
            known ->
                known.containsAll(roles)
                    ? Mono.<Void>empty()
                    : Mono.error(new ApiBadRequestException("/api/admin", "Unknown role")));
  }

  private Mono<Void> requireKnownLocations(Set<Long> locationIds) {
    if (locationIds.isEmpty()) {
      return Mono.empty();
    }
    return authRepository
        .findExistingLocationIds(locationIds)
        .flatMap(
            known ->
                known.containsAll(locationIds)
                    ? Mono.<Void>empty()
                    : Mono.error(
                        new ApiBadRequestException("/api/admin/users", "Unknown location")));
  }

  private Mono<Set<Permission>> permissionsOf(Collection<String> roles) {
    if (roles.isEmpty()) {
      return Mono.just(Set.of());
    }
    return authRepository.findPermissions(roles).map(this::toPermissions);
  }

  private Set<Permission> toPermissions(Collection<String> names) {
    return Arrays.stream(Permission.values())
        .filter(p -> names.contains(p.name()))
        .collect(Collectors.toUnmodifiableSet());
  }
}
