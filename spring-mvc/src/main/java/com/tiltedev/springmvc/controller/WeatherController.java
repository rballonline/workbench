package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.model.response.WeatherResponse;
import com.tiltedev.springmvc.service.WeatherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/weather")
@RequiredArgsConstructor
public class WeatherController {

  private final WeatherService service;

  @GetMapping("/city/{cityName}")
  public WeatherResponse getWeatherByCity(@PathVariable String cityName) {
    return service.getWeatherByCity(cityName);
  }
}
