package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.model.request.CitySearchRequest;
import com.tiltedev.springmvc.model.response.CitySearchResponse;
import com.tiltedev.springmvc.service.CitySearchService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CitySearchController {

  private final CitySearchService service;

  @GetMapping("/search")
  public List<CitySearchResponse> search(@ModelAttribute @Valid CitySearchRequest request) {
    return service.search(request.getQ());
  }
}
