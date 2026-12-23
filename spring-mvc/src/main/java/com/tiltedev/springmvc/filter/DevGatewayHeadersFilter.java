package com.tiltedev.springmvc.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Profile("local")
@RequiredArgsConstructor
public class DevGatewayHeadersFilter extends OncePerRequestFilter {

  @Value("${app.auth.headers.user-id}")
  private final String userIdHeader;

  @Value("${app.auth.headers.first-name}")
  private final String firstNameHeader;

  @Value("${app.auth.headers.last-name}")
  private final String lastNameHeader;

  @Value("${app.auth.headers.display-name}")
  private final String displayNameHeader;

  @Value("${app.auth.headers.email}")
  private final String emailHeader;

  @Value("${app.auth.headers.roles}")
  private final String rolesHeader;

  @Value("${app.auth.dev-user.id}")
  private final String id;

  @Value("${app.auth.dev-user.first-name}")
  private final String firstName;

  @Value("${app.auth.dev-user.last-name}")
  private final String lastName;

  @Value("${app.auth.dev-user.display-name}")
  private final String displayName;

  @Value("${app.auth.dev-user.email}")
  private final String email;

  @Value("${app.auth.dev-user.roles}")
  private final List<String> roles;

  private final ObjectMapper objectMapper;
  private final Environment environment;

  @PostConstruct
  void refuseProduction() {
    if (environment.acceptsProfiles(Profiles.of("prod", "production"))) {
      throw new IllegalStateException(
          "DevGatewayHeadersFilter must not run with a production profile active");
    }
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    var existing = request.getHeader(userIdHeader);
    if (existing != null && !existing.isBlank()) {
      chain.doFilter(request, response);
      return;
    }
    chain.doFilter(new Wrapper(request, defaults()), response);
  }

  private Map<String, String> defaults() throws JsonProcessingException {
    return Map.of(
        userIdHeader.toLowerCase(), id,
        firstNameHeader.toLowerCase(), firstName,
        lastNameHeader.toLowerCase(), lastName,
        displayNameHeader.toLowerCase(), displayName,
        emailHeader.toLowerCase(), email,
        rolesHeader.toLowerCase(), objectMapper.writeValueAsString(roles));
  }

  private static class Wrapper extends HttpServletRequestWrapper {

    private final Map<String, String> headers;

    Wrapper(HttpServletRequest request, Map<String, String> headers) {
      super(request);
      this.headers = headers;
    }

    @Override
    public String getHeader(String name) {
      var value = headers.get(name.toLowerCase());
      return value != null ? value : super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
      var value = headers.get(name.toLowerCase());
      return value != null ? Collections.enumeration(List.of(value)) : super.getHeaders(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
      var names = new HashSet<>(Collections.list(super.getHeaderNames()));
      names.addAll(headers.keySet());
      return Collections.enumeration(names);
    }
  }
}
