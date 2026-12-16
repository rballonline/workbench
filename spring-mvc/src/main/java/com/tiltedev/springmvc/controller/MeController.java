package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.model.projection.AppUser;
import com.tiltedev.springmvc.model.response.MeResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeController {

  @GetMapping
  public MeResponse me(@AuthenticationPrincipal AppUser user) {
    return MeResponse.from(user);
  }
}
