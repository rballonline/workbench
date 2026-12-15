package com.tiltedev.springmvc.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(RequirePermissionTest.Config.class)
class RequirePermissionTest {

  @Configuration
  @EnableMethodSecurity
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
    public String delete() {
      return "deleted";
    }
  }

  @Autowired Guarded guarded;

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  private String callAs(String... authorities) {
    var auth =
        UsernamePasswordAuthenticationToken.authenticated(
            "user", null, Set.of(authorities).stream().map(SimpleGrantedAuthority::new).toList());
    SecurityContextHolder.getContext().setAuthentication(auth);
    return guarded.delete();
  }

  @Test
  void allowsCallerWithThePermission() {
    assertThat(callAs("DESTINATION_DELETE")).isEqualTo("deleted");
  }

  @Test
  void deniesCallerWithOnlyOtherPermissions() {
    assertThatThrownBy(() -> callAs("DESTINATION_READ", "DESTINATION_WRITE"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void deniesCallerWithNoAuthorities() {
    assertThatThrownBy(() -> callAs()).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void rejectsUnauthenticatedCaller() {
    assertThatThrownBy(() -> guarded.delete()).isInstanceOf(AuthenticationException.class);
  }
}
