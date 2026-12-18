package com.tiltedev.springreactive.model.response;

import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.security.Permission;
import java.util.Set;

public record MeResponse(
    String id,
    String name,
    String firstName,
    String lastName,
    String email,
    Set<String> roles,
    Set<Permission> permissions,
    Set<Long> locationIds) {

  public static MeResponse from(AppUser user) {
    var g = user.gateway();
    var name = g.displayName() != null ? g.displayName() : g.userId();
    return new MeResponse(
        g.userId(),
        name,
        g.firstName(),
        g.lastName(),
        g.email(),
        g.roles(),
        user.permissions(),
        user.locationIds());
  }
}
