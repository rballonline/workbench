package com.tiltedev.springmvc.support;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

public final class GatewayUsers {

  private GatewayUsers() {}

  public static RequestPostProcessor asUser(String id, String... roles) {
    var json =
        Arrays.stream(roles).map(r -> "\"" + r + "\"").collect(Collectors.joining(",", "[", "]"));
    return request -> {
      request.addHeader("X-User-Id", id);
      request.addHeader("X-Roles", json);
      return request;
    };
  }
}
