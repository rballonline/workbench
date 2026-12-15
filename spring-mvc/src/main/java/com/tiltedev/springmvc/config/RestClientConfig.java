package com.tiltedev.springmvc.config;

import java.net.http.HttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

  private static RestClient.Builder builder(HttpClientConfig properties, String baseUrl) {
    var httpClient = HttpClient.newBuilder().connectTimeout(properties.getTimeout()).build();
    var factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(properties.getTimeout());
    return RestClient.builder().requestFactory(factory).baseUrl(baseUrl);
  }

  @Bean
  public RestClient geocodingRestClient(HttpClientConfig properties) {
    return builder(properties, "https://geocoding-api.open-meteo.com").build();
  }

  @Bean
  public RestClient forecastRestClient(HttpClientConfig properties) {
    return builder(properties, "https://api.open-meteo.com").build();
  }

  @Bean
  public RestClient countriesRestClient(
      HttpClientConfig properties, @Value("${app.restcountries.api-key}") String apiKey) {
    return builder(properties, "https://api.restcountries.com")
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
        .build();
  }

  @Bean
  public RestClient issRestClient(HttpClientConfig properties) {
    return builder(properties, "http://api.open-notify.org").build();
  }

  /**
   * Base client for Anthropic calls - no {@code x-api-key} header here since that is
   * bring-your-own-key per request, not app config. Callers mutate in the header per call.
   */
  @Bean
  public RestClient anthropicRestClient(HttpClientConfig properties) {
    return builder(properties, "https://api.anthropic.com")
        .defaultHeader("anthropic-version", "2023-06-01")
        .build();
  }

  /**
   * OAuth2-authenticated client for machine-to-machine calls. Configure
   * spring.security.oauth2.client.* properties to point at your provider. This client fetches and
   * caches a client-credentials token automatically.
   */
  @Bean
  public RestClient oAuth2RestClient(
      HttpClientConfig properties, OAuth2AuthorizedClientManager authorizedClientManager) {
    var oauth2 = new OAuth2ClientHttpRequestInterceptor(authorizedClientManager);
    oauth2.setClientRegistrationIdResolver(request -> "my-api");
    return RestClient.builder().requestInterceptor(oauth2).build();
  }
}
