package com.tiltedev.springmvc.config;

import com.tiltedev.springmvc.filter.DevGatewayHeadersFilter;
import com.tiltedev.springmvc.filter.GatewayAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      GatewayAuthenticationFilter gatewayAuthenticationFilter,
      ObjectProvider<DevGatewayHeadersFilter> devGatewayHeadersFilter)
      throws Exception {
    http.addFilterBefore(gatewayAuthenticationFilter, AnonymousAuthenticationFilter.class);
    devGatewayHeadersFilter.ifAvailable(
        f -> http.addFilterBefore(f, GatewayAuthenticationFilter.class));
    return http.csrf(
            csrf -> csrf.disable()) // stateless API - no session cookies, so no CSRF surface
        .httpBasic(httpBasic -> httpBasic.disable())
        .formLogin(formLogin -> formLogin.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                    (request, response, ex) ->
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED)))
        .authorizeHttpRequests(
            a -> a.requestMatchers("/api/**").authenticated().anyRequest().permitAll())
        .build();
  }

  @Bean
  public FilterRegistrationBean<GatewayAuthenticationFilter> gatewayFilterRegistration(
      GatewayAuthenticationFilter filter) {
    var registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  @Profile("local")
  public FilterRegistrationBean<DevGatewayHeadersFilter> devGatewayHeadersRegistration(
      DevGatewayHeadersFilter filter) {
    var registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  static AnnotationTemplateExpressionDefaults templateDefaults() {
    return new AnnotationTemplateExpressionDefaults();
  }

  @Bean
  public OAuth2AuthorizedClientManager authorizedClientManager(
      ClientRegistrationRepository registrationRepository,
      OAuth2AuthorizedClientService authorizedClientService) {

    return new AuthorizedClientServiceOAuth2AuthorizedClientManager(
        registrationRepository, authorizedClientService);
  }
}
