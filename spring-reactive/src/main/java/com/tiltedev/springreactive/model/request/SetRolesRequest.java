package com.tiltedev.springreactive.model.request;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record SetRolesRequest(@NotNull Set<String> roles) {}
