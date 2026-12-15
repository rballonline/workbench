package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.dto.result.CountryApiResult;
import com.tiltedev.springmvc.dto.result.CountryApiV5Response;
import com.tiltedev.springmvc.exception.ApiNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class CountryApiService {

  private static final String PATH = "/countries/v5";

  private final BlockingHttpClient httpClient;
  private final RestClient countriesRestClient;

  public CountryApiResult fetchByCode(String alpha2Code) {
    log.debug("Fetching country by code: {}", alpha2Code);
    var response =
        httpClient.get(
            countriesRestClient,
            PATH,
            CountryApiV5Response.class,
            uri -> uri.queryParam("codes.alpha_2", alpha2Code));
    return firstResult(PATH, response);
  }

  public CountryApiResult fetchByName(String name) {
    log.debug("Fetching country by name: {}", name);
    var response =
        httpClient.get(
            countriesRestClient,
            PATH,
            CountryApiV5Response.class,
            uri -> uri.queryParam("q", name));
    return firstResult(PATH, response);
  }

  private static CountryApiResult firstResult(String path, CountryApiV5Response response) {
    var objects =
        response != null && response.getData() != null ? response.getData().getObjects() : null;
    if (objects == null || objects.isEmpty()) {
      throw new ApiNotFoundException(path, "No country found");
    }
    return objects.get(0);
  }
}
