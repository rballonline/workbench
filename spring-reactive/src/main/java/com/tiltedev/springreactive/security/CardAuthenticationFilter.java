package com.tiltedev.springreactive.security;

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
public class CardAuthenticationFilter implements WebFilter {

  private final CardReader cardReader;
  private final AccessService accessService;

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    return cardReader
        .readCardId(exchange)
        .flatMap(id -> accessService.findUser(id))
        .map(user -> Optional.of(toAuthentication(user)))
        .defaultIfEmpty(Optional.empty())
        .flatMap(
            auth -> {
              var next = chain.filter(exchange);
              return auth.map(
                      a -> next.contextWrite(ReactiveSecurityContextHolder.withAuthentication(a)))
                  .orElse(next);
            });
  }

  private UsernamePasswordAuthenticationToken toAuthentication(AppUser user) {
    var authorities =
        user.permissions().stream()
            .map(p -> new SimpleGrantedAuthority(p.authority()))
            .collect(Collectors.toSet());
    return UsernamePasswordAuthenticationToken.authenticated(user, null, authorities);
  }
}
