package com.tiltedev.springmvc.model.response;

import com.tiltedev.springmvc.security.Permission;
import java.util.Set;

public record AdminRoleResponse(String name, Set<Permission> permissions) {}
