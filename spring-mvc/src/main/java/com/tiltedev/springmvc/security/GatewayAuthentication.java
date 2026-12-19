package com.tiltedev.springmvc.security;

import com.tiltedev.springmvc.model.projection.AppUser;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public class GatewayAuthentication extends AbstractAuthenticationToken {

  private final AppUser user;

  public GatewayAuthentication(AppUser user) {
    super(authorities(user));
    this.user = user;
    setAuthenticated(true);
  }

  @Override
  public Object getCredentials() {
    // The gateway already authenticated the user, so there is no credential to hold
    return null;
  }

  @Override
  public AppUser getPrincipal() {
    return user;
  }

  private static Set<GrantedAuthority> authorities(AppUser user) {
    return user.permissions().stream()
        .map(p -> new SimpleGrantedAuthority(p.name()))
        .collect(Collectors.toSet());
  }
}
