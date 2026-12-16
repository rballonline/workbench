package com.tiltedev.springreactive.security;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

@Component
@RequiredArgsConstructor
public class GatewayHeaders {

  @Value("${app.auth.headers.user-id:X-User-Id}")
  private final String userId;

  @Value("${app.auth.headers.first-name:X-First-Name}")
  private final String firstName;

  @Value("${app.auth.headers.last-name:X-Last-Name}")
  private final String lastName;

  @Value("${app.auth.headers.display-name:X-Display-Name}")
  private final String displayName;

  @Value("${app.auth.headers.email:X-Email}")
  private final String email;

  @Value("${app.auth.headers.roles:X-Roles}")
  private final String roles;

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
