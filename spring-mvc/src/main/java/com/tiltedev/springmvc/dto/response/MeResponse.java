package com.tiltedev.springmvc.dto.response;

import com.tiltedev.springmvc.security.AppUser;
import com.tiltedev.springmvc.security.Permission;
import java.util.Set;

public record MeResponse(String id, String name, Set<String> roles, Set<Permission> permissions) {

  public static MeResponse from(AppUser user) {
    return new MeResponse(user.id(), user.name(), user.roles(), user.permissions());
  }
}
