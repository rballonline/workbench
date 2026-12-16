package com.tiltedev.springmvc.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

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

  public Optional<GatewayUser> read(HttpServletRequest request) {
    return value(request, userId)
        .map(
            id ->
                new GatewayUser(
                    id,
                    value(request, firstName).orElse(null),
                    value(request, lastName).orElse(null),
                    value(request, displayName).orElse(null),
                    value(request, email).orElse(null),
                    roles(request)));
  }

  private Optional<String> value(HttpServletRequest request, String name) {
    return Optional.ofNullable(request.getHeader(name)).map(String::trim).filter(v -> !v.isEmpty());
  }

  private Set<String> roles(HttpServletRequest request) {
    return value(request, roles)
        .map(
            v ->
                Arrays.stream(v.split(","))
                    .map(String::trim)
                    .filter(r -> !r.isEmpty())
                    .collect(Collectors.toUnmodifiableSet()))
        .orElse(Set.of());
  }
}
