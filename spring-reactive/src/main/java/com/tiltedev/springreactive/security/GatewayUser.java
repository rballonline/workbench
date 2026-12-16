package com.tiltedev.springreactive.security;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record GatewayUser(
    @NotBlank String userId,
    String firstName,
    String lastName,
    String displayName,
    @NotBlank @Email String email,
    Set<String> roles) {}
