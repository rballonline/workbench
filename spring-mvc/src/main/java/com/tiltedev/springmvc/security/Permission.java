package com.tiltedev.springmvc.security;

public enum Permission {
  DESTINATION_READ,
  DESTINATION_WRITE,
  DESTINATION_DELETE,
  PERMISSIONS_MANAGE;

  public String authority() {
    return name();
  }
}
