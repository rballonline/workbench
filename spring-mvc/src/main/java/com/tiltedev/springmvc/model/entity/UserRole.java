package com.tiltedev.springmvc.model.entity;

import org.springframework.data.relational.core.mapping.Table;

@Table("user_role")
public record UserRole(String roleName) {}
