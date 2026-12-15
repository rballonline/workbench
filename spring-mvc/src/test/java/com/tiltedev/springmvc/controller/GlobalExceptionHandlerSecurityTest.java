package com.tiltedev.springmvc.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiltedev.springmvc.exception.ApiBadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class GlobalExceptionHandlerSecurityTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @Test
  void accessDeniedBecomes403() {
    assertThat(handler.handleAccessDenied(new AccessDeniedException("no")).getStatus())
        .isEqualTo(403);
  }

  @Test
  void badRequestBecomes400WithMessage() {
    var p = handler.handleBadRequest(new ApiBadRequestException("/x", "nope"));
    assertThat(p.getStatus()).isEqualTo(400);
    assertThat(p.getDetail()).isEqualTo("nope");
  }
}
