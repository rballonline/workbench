package com.tiltedev.springreactive.security;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@SpringJUnitConfig(RequirePermissionTest.Config.class)
class RequirePermissionTest {

  @Configuration
  @EnableReactiveMethodSecurity
  static class Config {
    @Bean
    static AnnotationTemplateExpressionDefaults templateDefaults() {
      return new AnnotationTemplateExpressionDefaults();
    }

    @Bean
    Guarded guarded() {
      return new Guarded();
    }
  }

  static class Guarded {
    @RequirePermission(permission = Permission.DESTINATION_DELETE)
    public Mono<String> delete() {
      return Mono.just("deleted");
    }
  }

  @Autowired Guarded guarded;

  private Mono<String> callAs(String... authorities) {
    var auth =
        UsernamePasswordAuthenticationToken.authenticated(
            "user", null, Set.of(authorities).stream().map(SimpleGrantedAuthority::new).toList());
    return guarded.delete().contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
  }

  @Test
  void allowsCallerWithThePermission() {
    StepVerifier.create(callAs("DESTINATION_DELETE")).expectNext("deleted").verifyComplete();
  }

  @Test
  void deniesCallerWithOnlyOtherPermissions() {
    StepVerifier.create(callAs("DESTINATION_READ", "DESTINATION_WRITE"))
        .expectError(AccessDeniedException.class)
        .verify();
  }

  @Test
  void deniesCallerWithNoAuthorities() {
    StepVerifier.create(callAs()).expectError(AccessDeniedException.class).verify();
  }

  @Test
  void deniesUnauthenticatedCaller() {
    StepVerifier.create(guarded.delete()).expectError(AccessDeniedException.class).verify();
  }
}
