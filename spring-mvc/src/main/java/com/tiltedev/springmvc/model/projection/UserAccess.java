package com.tiltedev.springmvc.model.projection;

import com.tiltedev.springmvc.security.Permission;
import java.util.Set;

public record UserAccess(Set<Permission> permissions, Set<Long> locationIds) {}
