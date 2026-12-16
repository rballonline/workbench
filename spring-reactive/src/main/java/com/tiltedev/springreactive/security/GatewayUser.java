package com.tiltedev.springreactive.security;

import java.util.Set;

public record GatewayUser(
    String userId,
    String firstName,
    String lastName,
    String displayName,
    String email,
    Set<String> roles) {}
