package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.model.result.CountryApiResult;
import com.tiltedev.springmvc.service.CountryApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/countries")
@RequiredArgsConstructor
public class CountryController {

  private final CountryApiService service;

  @GetMapping("/{name}")
  public CountryApiResult getByName(@PathVariable String name) {
    return service.fetchByName(name);
  }
}
