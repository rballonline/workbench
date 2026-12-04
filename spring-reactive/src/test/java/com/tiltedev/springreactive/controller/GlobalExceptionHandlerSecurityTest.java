package com.tiltedev.springreactive.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiltedev.springreactive.exception.ApiBadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.test.StepVerifier;

class GlobalExceptionHandlerSecurityTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @Test
  void accessDeniedBecomes403() {
    StepVerifier.create(handler.handleAccessDenied(new AccessDeniedException("no")))
        .assertNext(p -> assertThat(p.getStatus()).isEqualTo(403))
        .verifyComplete();
  }

  @Test
  void badRequestBecomes400WithMessage() {
    StepVerifier.create(handler.handleBadRequest(new ApiBadRequestException("/x", "nope")))
        .assertNext(
            p -> {
              assertThat(p.getStatus()).isEqualTo(400);
              assertThat(p.getDetail()).isEqualTo("nope");
            })
        .verifyComplete();
  }
}
