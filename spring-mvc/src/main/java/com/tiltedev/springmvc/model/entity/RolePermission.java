package com.tiltedev.springmvc.model.entity;

import org.springframework.data.relational.core.mapping.Table;

@Table("role_permission")
public record RolePermission(String permission) {}
