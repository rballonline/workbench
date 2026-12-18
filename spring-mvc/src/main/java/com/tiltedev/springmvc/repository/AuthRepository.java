package com.tiltedev.springmvc.repository;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AuthRepository {

  private final JdbcClient db;

  public boolean userExists(String cardId) {
    return db.sql("SELECT 1 FROM app_user WHERE card_id = :id")
        .param("id", cardId)
        .query(Integer.class)
        .optional()
        .isPresent();
  }

  public Set<String> findRoles(String cardId) {
    return Set.copyOf(
        db.sql("SELECT role_name FROM user_role WHERE card_id = :id")
            .param("id", cardId)
            .query(String.class)
            .list());
  }

  public Map<String, String> findUserNames() {
    var result = new LinkedHashMap<String, String>();
    db.sql("SELECT card_id, name FROM app_user ORDER BY name")
        .query((rs, i) -> Map.entry(rs.getString("card_id"), rs.getString("name")))
        .list()
        .forEach(e -> result.put(e.getKey(), e.getValue()));
    return result;
  }

  public Map<String, Set<String>> findRolesByUser() {
    return pairs("SELECT card_id, role_name FROM user_role", String.class);
  }

  public Set<Long> findLocationIds(String cardId) {
    return Set.copyOf(
        db.sql("SELECT location_id FROM user_location WHERE card_id = :id")
            .param("id", cardId)
            .query(Long.class)
            .list());
  }

  public Map<String, Set<Long>> findLocationIdsByUser() {
    return pairs("SELECT card_id, location_id FROM user_location", Long.class);
  }

  public Map<Long, String> findLocations() {
    var result = new LinkedHashMap<Long, String>();
    db.sql("SELECT id, name FROM location ORDER BY name")
        .query((rs, i) -> Map.entry(rs.getLong("id"), rs.getString("name")))
        .list()
        .forEach(e -> result.put(e.getKey(), e.getValue()));
    return result;
  }

  public Set<Long> findExistingLocationIds(Collection<Long> ids) {
    return Set.copyOf(
        db.sql("SELECT id FROM location WHERE id IN (:ids)")
            .param("ids", ids)
            .query(Long.class)
            .list());
  }

  public void replaceUserLocations(String cardId, Collection<Long> locationIds) {
    db.sql("DELETE FROM user_location WHERE card_id = :id").param("id", cardId).update();
    for (var l : locationIds) {
      db.sql("INSERT INTO user_location (card_id, location_id) VALUES (:id, :loc)")
          .param("id", cardId)
          .param("loc", l)
          .update();
    }
  }

  public List<String> findRoleNames() {
    return db.sql("SELECT name FROM app_role ORDER BY name").query(String.class).list();
  }

  public Map<String, Set<String>> findPermissionsByRole() {
    return pairs("SELECT role_name, permission FROM role_permission", String.class);
  }

  public Set<String> findPermissions(Collection<String> roles) {
    return Set.copyOf(
        db.sql("SELECT DISTINCT permission FROM role_permission WHERE role_name IN (:roles)")
            .param("roles", roles)
            .query(String.class)
            .list());
  }

  public Set<String> findExistingRoles(Collection<String> roles) {
    return Set.copyOf(
        db.sql("SELECT name FROM app_role WHERE name IN (:roles)")
            .param("roles", roles)
            .query(String.class)
            .list());
  }

  public void replaceUserRoles(String cardId, Collection<String> roles) {
    db.sql("DELETE FROM user_role WHERE card_id = :id").param("id", cardId).update();
    for (var r : roles) {
      db.sql("INSERT INTO user_role (card_id, role_name) VALUES (:id, :role)")
          .param("id", cardId)
          .param("role", r)
          .update();
    }
  }

  public void replaceRolePermissions(String role, Collection<String> permissions) {
    db.sql("DELETE FROM role_permission WHERE role_name = :r").param("r", role).update();
    for (var p : permissions) {
      db.sql("INSERT INTO role_permission (role_name, permission) VALUES (:r, :p)")
          .param("r", role)
          .param("p", p)
          .update();
    }
  }

  private <V> Map<String, Set<V>> pairs(String sql, Class<V> valueType) {
    return db
        .sql(sql)
        .query((rs, i) -> Map.entry(rs.getString(1), rs.getObject(2, valueType)))
        .list()
        .stream()
        .collect(
            Collectors.groupingBy(
                Map.Entry::getKey,
                Collectors.mapping(Map.Entry::getValue, Collectors.toUnmodifiableSet())));
  }
}
