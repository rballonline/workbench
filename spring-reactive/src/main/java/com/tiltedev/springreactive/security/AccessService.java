package com.tiltedev.springreactive.security;

import com.tiltedev.springreactive.dto.response.AdminRoleResponse;
import com.tiltedev.springreactive.dto.response.AdminUserResponse;
import com.tiltedev.springreactive.exception.ApiBadRequestException;
import com.tiltedev.springreactive.exception.ApiNotFoundException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AccessService {

  static final String ADMIN_ROLE = "ADMIN";

  private final DatabaseClient db;

  public Mono<AppUser> findUser(String cardId) {
    return db.sql("SELECT name FROM app_user WHERE card_id = :id")
        .bind("id", cardId)
        .map(row -> row.get("name", String.class))
        .one()
        .flatMap(
            name ->
                rolesOf(cardId)
                    .collect(Collectors.toSet())
                    .flatMap(
                        roles ->
                            permissionsOf(roles)
                                .map(perms -> new AppUser(cardId, name, roles, perms))));
  }

  public Flux<AdminUserResponse> listUsers() {
    return db.sql("SELECT card_id, name FROM app_user ORDER BY name")
        .map(row -> new String[] {row.get("card_id", String.class), row.get("name", String.class)})
        .all()
        .concatMap(
            u ->
                rolesOf(u[0])
                    .collect(Collectors.toSet())
                    .map(roles -> new AdminUserResponse(u[0], u[1], roles)));
  }

  public Flux<AdminRoleResponse> listRoles() {
    return db.sql("SELECT name FROM app_role ORDER BY name")
        .map(row -> row.get("name", String.class))
        .all()
        .concatMap(r -> permissionsOf(Set.of(r)).map(p -> new AdminRoleResponse(r, p)));
  }

  @Transactional
  public Mono<Void> setUserRoles(String cardId, Set<String> roles) {
    return db.sql("SELECT 1 FROM app_user WHERE card_id = :id")
        .bind("id", cardId)
        .fetch()
        .first()
        .switchIfEmpty(Mono.error(new ApiNotFoundException("/api/admin/users", "Unknown user")))
        .then(requireKnownRoles(roles))
        .then(db.sql("DELETE FROM user_role WHERE card_id = :id").bind("id", cardId).then())
        .thenMany(
            Flux.fromIterable(roles)
                .concatMap(
                    r ->
                        db.sql("INSERT INTO user_role (card_id, role_name) VALUES (:id, :role)")
                            .bind("id", cardId)
                            .bind("role", r)
                            .then()))
        .then();
  }

  @Transactional
  public Mono<Void> setRolePermissions(String role, Set<Permission> permissions) {
    if (ADMIN_ROLE.equals(role) && !permissions.contains(Permission.PERMISSIONS_MANAGE)) {
      return Mono.error(
          new ApiBadRequestException(
              "/api/admin/roles", "ADMIN must keep " + Permission.PERMISSIONS_MANAGE));
    }
    return requireKnownRoles(Set.of(role))
        .then(db.sql("DELETE FROM role_permission WHERE role_name = :r").bind("r", role).then())
        .thenMany(
            Flux.fromIterable(permissions)
                .concatMap(
                    p ->
                        db.sql(
                                "INSERT INTO role_permission (role_name, permission) VALUES (:r, :p)")
                            .bind("r", role)
                            .bind("p", p.name())
                            .then()))
        .then();
  }

  private Mono<Void> requireKnownRoles(Set<String> roles) {
    if (roles.isEmpty()) {
      return Mono.empty();
    }
    return db.sql("SELECT name FROM app_role WHERE name IN (:roles)")
        .bind("roles", roles)
        .map(row -> row.get("name", String.class))
        .all()
        .collect(Collectors.toSet())
        .flatMap(
            known ->
                known.containsAll(roles)
                    ? Mono.<Void>empty()
                    : Mono.error(new ApiBadRequestException("/api/admin", "Unknown role")));
  }

  private Flux<String> rolesOf(String cardId) {
    return db.sql("SELECT role_name FROM user_role WHERE card_id = :id ORDER BY role_name")
        .bind("id", cardId)
        .map(row -> row.get("role_name", String.class))
        .all();
  }

  private Mono<Set<Permission>> permissionsOf(Collection<String> roles) {
    if (roles.isEmpty()) {
      return Mono.just(Set.of());
    }
    return db.sql("SELECT DISTINCT permission FROM role_permission WHERE role_name IN (:roles)")
        .bind("roles", roles)
        .map(row -> row.get("permission", String.class))
        .all()
        .collect(HashSet<Permission>::new, (set, name) -> parse(name, set))
        .map(Set::copyOf);
  }

  private void parse(String name, Set<Permission> into) {
    Arrays.stream(Permission.values())
        .filter(p -> p.name().equals(name))
        .findFirst()
        .ifPresent(into::add);
  }
}
