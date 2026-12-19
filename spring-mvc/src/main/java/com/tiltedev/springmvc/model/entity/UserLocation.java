package com.tiltedev.springmvc.model.entity;

import org.springframework.data.relational.core.mapping.Table;

@Table("user_location")
public record UserLocation(Long locationId) {}
