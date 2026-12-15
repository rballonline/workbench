package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.service.BlockingHttpClient;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

  public static final String REQUEST_ID_ATTRIBUTE = "requestId";
  private static final String REQUEST_ID_HEADER = "X-Request-Id";

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    var incomingRequestId = request.getHeader(REQUEST_ID_HEADER);
    var requestId =
        StringUtils.hasText(incomingRequestId) ? incomingRequestId : generateRequestId();
    request.setAttribute(REQUEST_ID_ATTRIBUTE, requestId);
    MDC.put(BlockingHttpClient.REQUEST_ID_MDC_KEY, requestId);

    var start = Instant.now();
    log.info(
        "[{}], Method Type: {}, Request URI: {}, Start Time: {}",
        requestId,
        request.getMethod(),
        request.getRequestURI(),
        start);
    try {
      chain.doFilter(request, response);
    } finally {
      var end = Instant.now();
      log.info(
          "[{}] Method Type: {}, Request URI: {}, End Time: {}, Elapsed: {}ms, Status: {}",
          requestId,
          request.getMethod(),
          request.getRequestURI(),
          end,
          Duration.between(start, end).toMillis(),
          response.getStatus());
      MDC.remove(BlockingHttpClient.REQUEST_ID_MDC_KEY);
    }
  }

  private static String generateRequestId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
  }
}
