package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.model.response.CitySearchResponse;
import com.tiltedev.springmvc.model.result.GeocodingResult;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class CitySearchService {

  private final BlockingHttpClient httpClient;
  private final RestClient geocodingRestClient;
  private final CountryApiService countryApiService;

  public List<CitySearchResponse> search(String query) {
    log.debug("Searching cities for: {}", query);
    var result =
        httpClient.get(
            geocodingRestClient,
            "/v1/search",
            GeocodingResult.class,
            uri ->
                uri.queryParam("name", query)
                    .queryParam("count", 5)
                    .queryParam("language", "en")
                    .queryParam("format", "json"));
    if (result == null || result.getResults() == null || result.getResults().isEmpty()) {
      return List.of();
    }
    return result.getResults().stream().map(this::enrich).toList();
  }

  private CitySearchResponse enrich(GeocodingResult.GeocodingEntry entry) {
    try {
      var country = countryApiService.fetchByCode(entry.getCountry_code());
      return CitySearchResponse.builder()
          .cityName(entry.getName())
          .latitude(entry.getLatitude())
          .longitude(entry.getLongitude())
          .countryCode(entry.getCountry_code().toUpperCase())
          .countryName(country.getCommonName())
          .capital(country.getCapitalCity())
          .region(country.getRegion())
          .flagUrl(country.getFlags() != null ? country.getFlags().getPng() : null)
          .build();
    } catch (RuntimeException e) {
      log.warn(
          "Could not enrich country {} for {}: {}",
          entry.getCountry_code(),
          entry.getName(),
          e.getMessage());
      return CitySearchResponse.builder()
          .cityName(entry.getName())
          .latitude(entry.getLatitude())
          .longitude(entry.getLongitude())
          .countryCode(
              entry.getCountry_code() != null ? entry.getCountry_code().toUpperCase() : null)
          .countryName(entry.getCountry())
          .build();
    }
  }
}
