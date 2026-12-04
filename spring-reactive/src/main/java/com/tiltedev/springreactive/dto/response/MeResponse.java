package com.tiltedev.springreactive.dto.response;

import com.tiltedev.springreactive.security.AppUser;
import com.tiltedev.springreactive.security.Permission;
import java.util.Set;

public record MeResponse(String id, String name, Set<String> roles, Set<Permission> permissions) {

  public static MeResponse from(AppUser user) {
    return new MeResponse(user.id(), user.name(), user.roles(), user.permissions());
  }
}
