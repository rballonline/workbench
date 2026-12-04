package com.tiltedev.springreactive.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiltedev.springreactive.dto.response.MeResponse;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PermissionTest {

  @Test
  void authorityIsTheEnumNameWhichIsWhatTheAnnotationTemplateChecks() {
    for (var p : Permission.values()) {
      assertThat(p.authority()).isEqualTo(p.name());
    }
  }

  @Test
  void meResponseCopiesTheUser() {
    var user = new AppUser("bob", "Bob", Set.of("VIEWER"), Set.of(Permission.DESTINATION_READ));

    var me = MeResponse.from(user);

    assertThat(me.id()).isEqualTo("bob");
    assertThat(me.name()).isEqualTo("Bob");
    assertThat(me.roles()).containsExactly("VIEWER");
    assertThat(me.permissions()).containsExactly(Permission.DESTINATION_READ);
  }
}
