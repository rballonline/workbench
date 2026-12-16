package com.tiltedev.springreactive.controller;

import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.model.response.MeResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/me")
public class MeController {

  @GetMapping
  public Mono<MeResponse> me(@AuthenticationPrincipal AppUser user) {
    return Mono.just(MeResponse.from(user));
  }
}
