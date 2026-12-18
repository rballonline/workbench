package com.tiltedev.springmvc.model.request;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record SetLocationsRequest(@NotNull Set<Long> locationIds) {}
