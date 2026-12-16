package com.tiltedev.springreactive.model.response;

import com.tiltedev.springreactive.security.Permission;
import java.util.Set;

public record AdminRoleResponse(String name, Set<Permission> permissions) {}
