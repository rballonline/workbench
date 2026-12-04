package com.tiltedev.springreactive.security;

import java.util.Set;

public record AppUser(String id, String name, Set<String> roles, Set<Permission> permissions) {}
