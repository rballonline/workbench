package com.tiltedev.springmvc.filter;

import com.tiltedev.springmvc.model.projection.AppUser;
import com.tiltedev.springmvc.security.GatewayHeaders;
import com.tiltedev.springmvc.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class GatewayAuthenticationFilter extends OncePerRequestFilter {

  private final GatewayHeaders gatewayHeaders;
  private final AuthService authService;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    gatewayHeaders
        .read(request)
        .flatMap(
            gateway ->
                authService
                    .findAccess(gateway.userId())
                    .map(a -> new AppUser(gateway, a.permissions(), a.locationIds())))
        .map(this::toAuthentication)
        .ifPresent(
            a -> {
              var context = SecurityContextHolder.createEmptyContext();
              context.setAuthentication(a);
              SecurityContextHolder.setContext(context);
            });
    chain.doFilter(request, response);
  }

  private UsernamePasswordAuthenticationToken toAuthentication(AppUser user) {
    var authorities =
        user.permissions().stream()
            .map(p -> new SimpleGrantedAuthority(p.authority()))
            .collect(Collectors.toSet());
    return UsernamePasswordAuthenticationToken.authenticated(user, null, authorities);
  }
}
