package com.tiltedev.springreactive.config;

import com.tiltedev.springreactive.filter.GatewayAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.oauth2.client.AuthorizedClientServiceReactiveOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
public class SecurityConfig {

  @Bean
  public SecurityWebFilterChain securityWebFilterChain(
      ServerHttpSecurity http, GatewayAuthenticationFilter gatewayAuthenticationFilter) {
    return http.csrf(
            ServerHttpSecurity.CsrfSpec
                ::disable) // stateless API - no session cookies, so no CSRF surface
        .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
        .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
        .addFilterAt(gatewayAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                    (exchange, ex) -> {
                      exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                      return exchange.getResponse().setComplete();
                    }))
        .authorizeExchange(
            exchanges ->
                exchanges.pathMatchers("/api/**").authenticated().anyExchange().permitAll())
        .build();
  }

  @Bean
  static AnnotationTemplateExpressionDefaults templateDefaults() {
    return new AnnotationTemplateExpressionDefaults();
  }

  @Bean
  public ReactiveOAuth2AuthorizedClientManager authorizedClientManager(
      ReactiveClientRegistrationRepository registrationRepository,
      ReactiveOAuth2AuthorizedClientService authorizedClientService) {

    return new AuthorizedClientServiceReactiveOAuth2AuthorizedClientManager(
        registrationRepository, authorizedClientService);
  }
}
