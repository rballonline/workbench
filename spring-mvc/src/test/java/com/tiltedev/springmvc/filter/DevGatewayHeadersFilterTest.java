package com.tiltedev.springmvc.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class DevGatewayHeadersFilterTest {

  private final DevGatewayHeadersFilter filter =
      new DevGatewayHeadersFilter(
          "X-User-Id",
          "X-First-Name",
          "X-Last-Name",
          "X-Display-Name",
          "X-Email",
          "X-Roles",
          "alice",
          "Alice",
          "Admin",
          "Alice Admin",
          "alice@example.com",
          List.of("ADMIN"),
          new ObjectMapper(),
          new MockEnvironment());
  private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/me");
  private final AtomicReference<HttpServletRequest> seen = new AtomicReference<>();

  private void run() throws Exception {
    filter.doFilter(
        request, new MockHttpServletResponse(), (req, res) -> seen.set((HttpServletRequest) req));
  }

  @Test
  void fillsDefaultsWhenNoUserHeader() throws Exception {
    run();

    assertThat(seen.get().getHeader("X-User-Id")).isEqualTo("alice");
    assertThat(seen.get().getHeader("X-Roles")).isEqualTo("[\"ADMIN\"]");
  }

  @Test
  void leavesRequestAloneWhenUserHeaderPresent() throws Exception {
    request.addHeader("X-User-Id", "bob");

    run();

    assertThat(seen.get().getHeader("X-User-Id")).isEqualTo("bob");
    assertThat(seen.get().getHeader("X-Roles")).isNull();
  }

  @Test
  void refusesToStartWithProductionProfile() {
    var env = new MockEnvironment();
    env.setActiveProfiles("local", "prod");
    var guarded =
        new DevGatewayHeadersFilter(
            "X-User-Id",
            "",
            "",
            "",
            "",
            "X-Roles",
            "",
            "",
            "",
            "",
            "",
            List.of(),
            new ObjectMapper(),
            env);

    assertThatThrownBy(guarded::refuseProduction).isInstanceOf(IllegalStateException.class);
  }
}
