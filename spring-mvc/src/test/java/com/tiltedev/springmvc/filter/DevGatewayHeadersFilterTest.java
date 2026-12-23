package com.tiltedev.springmvc.filter;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class DevGatewayHeadersFilterTest {

  private final DevGatewayHeadersFilter filter =
      new DevGatewayHeadersFilter(
          "X-User-Id", Map.of("x-user-id", "alice", "x-roles", "[\"ADMIN\"]"));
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
}
