package com.tiltedev.springmvc.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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

  private final ObjectMapper objectMapper;

  public Optional<GatewayUser> read(HttpServletRequest request) {
    var id = request.getHeader(userId);
    if (id == null || id.isBlank()) {
      return Optional.empty();
    }
    return Optional.of(
        new GatewayUser(
            id.trim(),
            request.getHeader(firstName),
            request.getHeader(lastName),
            request.getHeader(displayName),
            request.getHeader(email),
            roles(request)));
  }

  private Set<String> roles(HttpServletRequest request) {
    var v = request.getHeader(roles);
    if (v == null || v.isBlank()) {
      return Set.of();
    }
    try {
      var parsed = objectMapper.readValue(v, String[].class);
      if (parsed == null) {
        return Set.of();
      }
      return Arrays.stream(parsed)
          .filter(r -> r != null && !r.isBlank())
          .map(String::trim)
          .collect(Collectors.toUnmodifiableSet());
    } catch (JsonProcessingException e) {
      return Set.of();
    }
  }
}
