package com.tiltedev.springreactive.model.request;

import com.tiltedev.springreactive.security.Permission;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record SetPermissionsRequest(@NotNull Set<Permission> permissions) {}
