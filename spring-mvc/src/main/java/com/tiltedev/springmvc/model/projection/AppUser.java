package com.tiltedev.springmvc.model.projection;

import com.tiltedev.springmvc.security.GatewayUser;
import com.tiltedev.springmvc.security.Permission;
import java.util.Set;

public record AppUser(GatewayUser gateway, Set<Permission> permissions, Set<Long> locationIds) {

  public String id() {
    return gateway.userId();
  }

  public boolean canAccessLocation(Long locationId) {
    return locationId == null || locationIds.contains(locationId);
  }
}
