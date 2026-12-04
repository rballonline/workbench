package com.tiltedev.springreactive.dto.response;

import java.util.Set;

public record AdminUserResponse(String id, String name, Set<String> roles) {}
