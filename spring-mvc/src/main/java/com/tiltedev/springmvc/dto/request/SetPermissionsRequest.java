package com.tiltedev.springmvc.dto.request;

import com.tiltedev.springmvc.security.Permission;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record SetPermissionsRequest(@NotNull Set<Permission> permissions) {}
