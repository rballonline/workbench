package com.tiltedev.springreactive.filter;

import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.security.GatewayHeaders;
import com.tiltedev.springreactive.service.AuthService;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class GatewayAuthenticationFilter implements WebFilter {

  private final GatewayHeaders gatewayHeaders;
  private final AuthService authService;

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    var user = gatewayHeaders.read(exchange);
    if (user.isEmpty()) {
      return chain.filter(exchange);
    }
    var gateway = user.get();
    return authService
        .findAccess(gateway.userId())
        .map(
            a ->
                Optional.of(
                    toAuthentication(new AppUser(gateway, a.permissions(), a.locationIds()))))
        .defaultIfEmpty(Optional.empty())
        .flatMap(
            auth ->
                auth.map(
                        a ->
                            chain
                                .filter(exchange)
                                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(a)))
                    .orElseGet(() -> chain.filter(exchange)));
  }

  private UsernamePasswordAuthenticationToken toAuthentication(AppUser user) {
    var authorities =
        user.permissions().stream()
            .map(p -> new SimpleGrantedAuthority(p.authority()))
            .collect(Collectors.toSet());
    return UsernamePasswordAuthenticationToken.authenticated(user, null, authorities);
  }
}
