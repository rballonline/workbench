package com.tiltedev.springmvc.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tiltedev.springmvc.filter.DevGatewayHeadersFilter;
import java.util.HashMap;
import java.util.List;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("local")
public class DevGatewayConfig {

  @Bean
  @SneakyThrows
  public DevGatewayHeadersFilter devGatewayHeadersFilter(
      ObjectMapper objectMapper,
      @Value("${app.auth.headers.user-id:X-User-Id}") String userId,
      @Value("${app.auth.headers.first-name:X-First-Name}") String firstName,
      @Value("${app.auth.headers.last-name:X-Last-Name}") String lastName,
      @Value("${app.auth.headers.display-name:X-Display-Name}") String displayName,
      @Value("${app.auth.headers.email:X-Email}") String email,
      @Value("${app.auth.headers.roles:X-Roles}") String roles,
      @Value("${app.auth.dev-user.id:alice}") String devId,
      @Value("${app.auth.dev-user.first-name:Alice}") String devFirstName,
      @Value("${app.auth.dev-user.last-name:Admin}") String devLastName,
      @Value("${app.auth.dev-user.display-name:Alice Admin}") String devDisplayName,
      @Value("${app.auth.dev-user.email:alice@example.com}") String devEmail,
      @Value("${app.auth.dev-user.roles:ADMIN}") List<String> devRoles) {
    var defaults = new HashMap<String, String>();
    defaults.put(userId.toLowerCase(), devId);
    defaults.put(firstName.toLowerCase(), devFirstName);
    defaults.put(lastName.toLowerCase(), devLastName);
    defaults.put(displayName.toLowerCase(), devDisplayName);
    defaults.put(email.toLowerCase(), devEmail);
    defaults.put(roles.toLowerCase(), objectMapper.writeValueAsString(devRoles));
    return new DevGatewayHeadersFilter(userId, defaults);
  }

  @Bean
  public FilterRegistrationBean<DevGatewayHeadersFilter> devGatewayHeadersRegistration(
      DevGatewayHeadersFilter filter) {
    var registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }
}
