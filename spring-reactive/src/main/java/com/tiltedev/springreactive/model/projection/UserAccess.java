package com.tiltedev.springreactive.model.projection;

import com.tiltedev.springreactive.security.Permission;
import java.util.Set;

public record UserAccess(Set<Permission> permissions, Set<Long> locationIds) {}
