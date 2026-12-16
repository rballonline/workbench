package com.tiltedev.springmvc.model.request;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record SetRolesRequest(@NotNull Set<String> roles) {}
