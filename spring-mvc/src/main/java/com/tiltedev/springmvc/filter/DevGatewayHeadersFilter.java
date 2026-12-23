package com.tiltedev.springmvc.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
public class DevGatewayHeadersFilter extends OncePerRequestFilter {

  private final String userIdHeader;
  private final Map<String, String> defaults;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    var existing = request.getHeader(userIdHeader);
    if (existing != null && !existing.isBlank()) {
      chain.doFilter(request, response);
      return;
    }
    chain.doFilter(new Wrapper(request, defaults), response);
  }

  private static class Wrapper extends HttpServletRequestWrapper {

    private final Map<String, String> headers;

    Wrapper(HttpServletRequest request, Map<String, String> headers) {
      super(request);
      this.headers = headers;
    }

    @Override
    public String getHeader(String name) {
      var value = headers.get(name.toLowerCase());
      return value != null ? value : super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
      var value = headers.get(name.toLowerCase());
      return value != null ? Collections.enumeration(List.of(value)) : super.getHeaders(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
      var names = new HashSet<>(Collections.list(super.getHeaderNames()));
      names.addAll(headers.keySet());
      return Collections.enumeration(names);
    }
  }
}
