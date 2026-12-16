package com.tiltedev.springreactive.security;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

@Component
public class GatewayHeaders {

  private final String userId;
  private final String firstName;
  private final String lastName;
  private final String displayName;
  private final String email;
  private final String roles;

  public GatewayHeaders(
      @Value("${app.auth.headers.user-id:X-User-Id}") String userId,
      @Value("${app.auth.headers.first-name:X-First-Name}") String firstName,
      @Value("${app.auth.headers.last-name:X-Last-Name}") String lastName,
      @Value("${app.auth.headers.display-name:X-Display-Name}") String displayName,
      @Value("${app.auth.headers.email:X-Email}") String email,
      @Value("${app.auth.headers.roles:X-Roles}") String roles) {
    this.userId = userId;
    this.firstName = firstName;
    this.lastName = lastName;
    this.displayName = displayName;
    this.email = email;
    this.roles = roles;
  }

  public Optional<GatewayUser> read(ServerWebExchange exchange) {
    var headers = exchange.getRequest().getHeaders();
    return value(headers, userId)
        .map(
            id ->
                new GatewayUser(
                    id,
                    value(headers, firstName).orElse(null),
                    value(headers, lastName).orElse(null),
                    value(headers, displayName).orElse(null),
                    value(headers, email).orElse(null),
                    roles(headers)));
  }

  private Optional<String> value(HttpHeaders headers, String name) {
    return Optional.ofNullable(headers.getFirst(name)).map(String::trim).filter(v -> !v.isEmpty());
  }

  private Set<String> roles(HttpHeaders headers) {
    return value(headers, roles)
        .map(
            v ->
                Arrays.stream(v.split(","))
                    .map(String::trim)
                    .filter(r -> !r.isEmpty())
                    .collect(Collectors.toUnmodifiableSet()))
        .orElse(Set.of());
  }
}
