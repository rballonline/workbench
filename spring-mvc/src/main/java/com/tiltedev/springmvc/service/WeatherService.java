package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.exception.ApiNotFoundException;
import com.tiltedev.springmvc.model.response.WeatherResponse;
import com.tiltedev.springmvc.model.result.ForecastResult;
import com.tiltedev.springmvc.model.result.GeocodingResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherService {

  private final BlockingHttpClient httpClient;
  private final RestClient geocodingRestClient;
  private final RestClient forecastRestClient;

  public WeatherResponse getWeatherByCity(String cityName) {
    var entry = geocodeCity(cityName);
    var forecast = fetchForecast(entry.getLatitude(), entry.getLongitude());
    return WeatherResponse.builder()
        .cityName(entry.getName())
        .countryName(entry.getCountry())
        .latitude(entry.getLatitude())
        .longitude(entry.getLongitude())
        .temperatureCelsius(forecast.getCurrent().getTemperature())
        .windSpeedKmh(forecast.getCurrent().getWindSpeed())
        .humidity(forecast.getCurrent().getHumidity())
        .weatherCode(forecast.getCurrent().getWeatherCode())
        .build();
  }

  private GeocodingResult.GeocodingEntry geocodeCity(String cityName) {
    var result =
        httpClient.get(
            geocodingRestClient,
            "/v1/search",
            GeocodingResult.class,
            uri ->
                uri.queryParam("name", cityName)
                    .queryParam("count", 1)
                    .queryParam("language", "en")
                    .queryParam("format", "json"));
    if (result == null || result.getResults() == null || result.getResults().isEmpty()) {
      throw new ApiNotFoundException("/v1/search", "City not found: " + cityName);
    }
    return result.getResults().get(0);
  }

  private ForecastResult fetchForecast(double latitude, double longitude) {
    return httpClient.get(
        forecastRestClient,
        "/v1/forecast",
        ForecastResult.class,
        uri ->
            uri.queryParam("latitude", latitude)
                .queryParam("longitude", longitude)
                .queryParam(
                    "current", "temperature_2m,wind_speed_10m,relative_humidity_2m,weather_code"));
  }
}
