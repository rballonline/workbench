package com.tiltedev.springmvc.dto.response;

import com.tiltedev.springmvc.security.Permission;
import java.util.Set;

public record AdminRoleResponse(String name, Set<Permission> permissions) {}
