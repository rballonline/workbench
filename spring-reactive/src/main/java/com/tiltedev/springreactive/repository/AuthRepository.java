package com.tiltedev.springreactive.repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class AuthRepository {

  private final DatabaseClient db;

  public Mono<Boolean> userExists(String cardId) {
    return db.sql("SELECT 1 FROM app_user WHERE card_id = :id")
        .bind("id", cardId)
        .fetch()
        .first()
        .hasElement();
  }

  public Flux<String> findRoles(String cardId) {
    return db.sql("SELECT role_name FROM user_role WHERE card_id = :id")
        .bind("id", cardId)
        .map(row -> row.get("role_name", String.class))
        .all();
  }

  public Mono<Map<String, String>> findUserNames() {
    return db.sql("SELECT card_id, name FROM app_user ORDER BY name")
        .map(row -> Map.entry(row.get("card_id", String.class), row.get("name", String.class)))
        .all()
        .collect(LinkedHashMap<String, String>::new, (map, e) -> map.put(e.getKey(), e.getValue()))
        .map(m -> m);
  }

  public Mono<Map<String, Set<String>>> findRolesByUser() {
    return pairs("SELECT card_id, role_name FROM user_role");
  }

  public Mono<Set<Long>> findLocationIds(String cardId) {
    return db.sql("SELECT location_id FROM user_location WHERE card_id = :id")
        .bind("id", cardId)
        .map(row -> row.get("location_id", Long.class))
        .all()
        .collect(HashSet<Long>::new, Set::add)
        .map(Set::copyOf);
  }

  public Mono<Map<String, Set<Long>>> findLocationIdsByUser() {
    return db.sql("SELECT card_id, location_id FROM user_location")
        .map(row -> Map.entry(row.get(0, String.class), row.get(1, Long.class)))
        .all()
        .collect(
            HashMap<String, Set<Long>>::new,
            (map, e) -> map.computeIfAbsent(e.getKey(), k -> new HashSet<>()).add(e.getValue()))
        .map(m -> m);
  }

  public Mono<Map<Long, String>> findLocations() {
    return db.sql("SELECT id, name FROM location ORDER BY name")
        .map(row -> Map.entry(row.get("id", Long.class), row.get("name", String.class)))
        .all()
        .collect(LinkedHashMap<Long, String>::new, (map, e) -> map.put(e.getKey(), e.getValue()))
        .map(m -> m);
  }

  public Mono<Set<Long>> findExistingLocationIds(Collection<Long> ids) {
    return db.sql("SELECT id FROM location WHERE id IN (:ids)")
        .bind("ids", ids)
        .map(row -> row.get("id", Long.class))
        .all()
        .collect(HashSet<Long>::new, Set::add)
        .map(Set::copyOf);
  }

  public Mono<Void> replaceUserLocations(String cardId, Collection<Long> locationIds) {
    return db.sql("DELETE FROM user_location WHERE card_id = :id")
        .bind("id", cardId)
        .then()
        .thenMany(
            Flux.fromIterable(locationIds)
                .concatMap(
                    l ->
                        db.sql(
                                "INSERT INTO user_location (card_id, location_id) VALUES (:id, :loc)")
                            .bind("id", cardId)
                            .bind("loc", l)
                            .then()))
        .then();
  }

  public Flux<String> findRoleNames() {
    return db.sql("SELECT name FROM app_role ORDER BY name")
        .map(row -> row.get("name", String.class))
        .all();
  }

  public Mono<Map<String, Set<String>>> findPermissionsByRole() {
    return pairs("SELECT role_name, permission FROM role_permission");
  }

  public Mono<Set<String>> findPermissions(Collection<String> roles) {
    return db.sql("SELECT DISTINCT permission FROM role_permission WHERE role_name IN (:roles)")
        .bind("roles", roles)
        .map(row -> row.get("permission", String.class))
        .all()
        .collect(HashSet<String>::new, Set::add)
        .map(Set::copyOf);
  }

  public Mono<Set<String>> findExistingRoles(Collection<String> roles) {
    return db.sql("SELECT name FROM app_role WHERE name IN (:roles)")
        .bind("roles", roles)
        .map(row -> row.get("name", String.class))
        .all()
        .collect(HashSet<String>::new, Set::add)
        .map(Set::copyOf);
  }

  public Mono<Void> replaceUserRoles(String cardId, Collection<String> roles) {
    return db.sql("DELETE FROM user_role WHERE card_id = :id")
        .bind("id", cardId)
        .then()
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

  public Mono<Void> replaceRolePermissions(String role, Collection<String> permissions) {
    return db.sql("DELETE FROM role_permission WHERE role_name = :r")
        .bind("r", role)
        .then()
        .thenMany(
            Flux.fromIterable(permissions)
                .concatMap(
                    p ->
                        db.sql(
                                "INSERT INTO role_permission (role_name, permission) VALUES (:r, :p)")
                            .bind("r", role)
                            .bind("p", p)
                            .then()))
        .then();
  }

  private Mono<Map<String, Set<String>>> pairs(String sql) {
    return db.sql(sql)
        .map(row -> Map.entry(row.get(0, String.class), row.get(1, String.class)))
        .all()
        .collect(
            HashMap<String, Set<String>>::new,
            (map, e) -> map.computeIfAbsent(e.getKey(), k -> new HashSet<>()).add(e.getValue()))
        .map(m -> m);
  }
}
