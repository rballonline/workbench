package com.tiltedev.springmvc.model.response;

import java.util.Set;

public record AdminUserResponse(
    String id, String name, Set<String> roles, Set<LocationResponse> locations) {}
