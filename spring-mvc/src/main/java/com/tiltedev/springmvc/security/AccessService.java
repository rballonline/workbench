package com.tiltedev.springmvc.security;

import com.tiltedev.springmvc.dto.response.AdminRoleResponse;
import com.tiltedev.springmvc.dto.response.AdminUserResponse;
import com.tiltedev.springmvc.exception.ApiBadRequestException;
import com.tiltedev.springmvc.exception.ApiNotFoundException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccessService {

  static final String ADMIN_ROLE = "ADMIN";

  private final JdbcClient db;

  public Optional<AppUser> findUser(String cardId) {
    return db.sql("SELECT name FROM app_user WHERE card_id = :id")
        .param("id", cardId)
        .query(String.class)
        .optional()
        .map(
            name -> {
              var roles = Set.copyOf(rolesOf(cardId));
              return new AppUser(cardId, name, roles, permissionsOf(roles));
            });
  }

  public List<AdminUserResponse> listUsers() {
    return db
        .sql("SELECT card_id, name FROM app_user ORDER BY name")
        .query((rs, i) -> new String[] {rs.getString("card_id"), rs.getString("name")})
        .list()
        .stream()
        .map(u -> new AdminUserResponse(u[0], u[1], Set.copyOf(rolesOf(u[0]))))
        .toList();
  }

  public List<AdminRoleResponse> listRoles() {
    return db.sql("SELECT name FROM app_role ORDER BY name").query(String.class).list().stream()
        .map(r -> new AdminRoleResponse(r, permissionsOf(Set.of(r))))
        .toList();
  }

  @Transactional
  public void setUserRoles(String cardId, Set<String> roles) {
    var exists =
        db.sql("SELECT 1 FROM app_user WHERE card_id = :id")
            .param("id", cardId)
            .query(Integer.class)
            .optional()
            .isPresent();
    if (!exists) {
      throw new ApiNotFoundException("/api/admin/users", "Unknown user");
    }
    requireKnownRoles(roles);
    db.sql("DELETE FROM user_role WHERE card_id = :id").param("id", cardId).update();
    for (var r : roles) {
      db.sql("INSERT INTO user_role (card_id, role_name) VALUES (:id, :role)")
          .param("id", cardId)
          .param("role", r)
          .update();
    }
  }

  @Transactional
  public void setRolePermissions(String role, Set<Permission> permissions) {
    if (ADMIN_ROLE.equals(role) && !permissions.contains(Permission.PERMISSIONS_MANAGE)) {
      throw new ApiBadRequestException(
          "/api/admin/roles", "ADMIN must keep " + Permission.PERMISSIONS_MANAGE);
    }
    requireKnownRoles(Set.of(role));
    db.sql("DELETE FROM role_permission WHERE role_name = :r").param("r", role).update();
    for (var p : permissions) {
      db.sql("INSERT INTO role_permission (role_name, permission) VALUES (:r, :p)")
          .param("r", role)
          .param("p", p.name())
          .update();
    }
  }

  private void requireKnownRoles(Set<String> roles) {
    if (roles.isEmpty()) {
      return;
    }
    var known =
        Set.copyOf(
            db.sql("SELECT name FROM app_role WHERE name IN (:roles)")
                .param("roles", roles)
                .query(String.class)
                .list());
    if (!known.containsAll(roles)) {
      throw new ApiBadRequestException("/api/admin", "Unknown role");
    }
  }

  private List<String> rolesOf(String cardId) {
    return db.sql("SELECT role_name FROM user_role WHERE card_id = :id ORDER BY role_name")
        .param("id", cardId)
        .query(String.class)
        .list();
  }

  private Set<Permission> permissionsOf(Collection<String> roles) {
    if (roles.isEmpty()) {
      return Set.of();
    }
    var result = new HashSet<Permission>();
    db.sql("SELECT DISTINCT permission FROM role_permission WHERE role_name IN (:roles)")
        .param("roles", roles)
        .query(String.class)
        .list()
        .forEach(name -> parse(name, result));
    return Set.copyOf(result);
  }

  private void parse(String name, Set<Permission> into) {
    Arrays.stream(Permission.values())
        .filter(p -> p.name().equals(name))
        .findFirst()
        .ifPresent(into::add);
  }
}
