package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.model.response.IssResponse;
import com.tiltedev.springmvc.service.IssService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/iss")
@RequiredArgsConstructor
public class IssController {

  private final IssService service;

  @GetMapping
  public IssResponse getCurrentPosition() {
    return service.getCurrentPosition();
  }
}
