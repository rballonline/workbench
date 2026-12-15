package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.config.HttpClientConfig;
import com.tiltedev.springmvc.exception.*;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

@Slf4j
@Component
@RequiredArgsConstructor
public class BlockingHttpClient {

  private static final Set<String> IDEMPOTENT_METHODS = Set.of("GET", "PUT", "DELETE");

  /** MDC key {@link com.tiltedev.springmvc.controller.RequestLoggingFilter} writes the id under. */
  public static final String REQUEST_ID_MDC_KEY = "requestId";

  private final HttpClientConfig properties;

  public <T> T get(
      RestClient client, String path, Class<T> responseType, Consumer<UriBuilder> uriQueryParams) {
    return execute(
        "GET",
        path,
        requestId ->
            client
                .get()
                .uri(
                    uriBuilder -> {
                      uriQueryParams.accept(uriBuilder.path(path));
                      return uriBuilder.build();
                    })
                .header("X-Request-Id", requestId)
                .retrieve()
                .body(responseType));
  }

  public <B, T> T post(RestClient client, String path, B body, Class<T> responseType) {
    return execute(
        "POST",
        path,
        requestId ->
            client
                .post()
                .uri(path)
                .header("X-Request-Id", requestId)
                .body(body)
                .retrieve()
                .body(responseType));
  }

  public <B, T> T put(RestClient client, String path, B body, Class<T> responseType) {
    return execute(
        "PUT",
        path,
        requestId ->
            client
                .put()
                .uri(path)
                .header("X-Request-Id", requestId)
                .body(body)
                .retrieve()
                .body(responseType));
  }

  public void delete(RestClient client, String path) {
    execute(
        "DELETE",
        path,
        requestId ->
            client
                .delete()
                .uri(path)
                .header("X-Request-Id", requestId)
                .retrieve()
                .toBodilessEntity());
  }

  private <T> T execute(String method, String path, Function<String, T> call) {
    var requestId = resolveRequestId();
    var cfg = properties.getRetry();
    var maxRetries =
        cfg.isEnabled() && isMethodRetryable(method, cfg) ? Math.max(0, cfg.getMaxRetries()) : 0;
    var attempt = 0;
    while (true) {
      try {
        log.debug("[{}] -> {} {}", requestId, method, path);
        var result = call.apply(requestId);
        log.debug("[{}] <- {} {} success", requestId, method, path);
        return result;
      } catch (RuntimeException raw) {
        var e = translate(method + " " + path, raw);
        logFailure(requestId, method, path, e);
        if (attempt >= maxRetries || !isTransient(e)) {
          throw e;
        }
        log.warn(
            "[{}] retry {} {} {}/{}: {}",
            requestId,
            method,
            path,
            attempt + 1,
            maxRetries,
            e.getMessage());
        sleep(backoff(attempt, cfg));
        attempt++;
      }
    }
  }

  private static RuntimeException translate(String label, RuntimeException e) {
    if (e instanceof ApiException) {
      return e;
    }
    if (e instanceof RestClientResponseException r) {
      var code = r.getStatusCode().value();
      var body = r.getResponseBodyAsString();
      return switch (code) {
        case 400 -> new ApiBadRequestException(label, body);
        case 401 -> new ApiUnauthorizedException(label, body);
        case 403 -> new ApiForbiddenException(label, body);
        case 404 -> new ApiNotFoundException(label, body);
        case 408, 504 -> new ApiTimeoutException(label, body);
        case 503 -> new ApiUnavailableException(label, body);
        default ->
            r.getStatusCode().is5xxServerError() ? new ApiServerException(code, label, body) : r;
      };
    }
    if (e instanceof ResourceAccessException r) {
      if (r.getCause() instanceof HttpTimeoutException
          || r.getCause() instanceof SocketTimeoutException) {
        return new ApiTimeoutException(label, "Request timed out: " + r.getMessage());
      }
      return new ApiConnectionException(label, r.getMessage(), r);
    }
    if (e instanceof RestClientException r && hasCause(r, HttpMessageNotReadableException.class)) {
      return new ApiIncompleteResponseException(label, r.getMessage(), r);
    }
    return e;
  }

  private static boolean hasCause(Throwable t, Class<? extends Throwable> type) {
    for (Throwable c = t; c != null; c = c.getCause()) {
      if (type.isInstance(c)) {
        return true;
      }
    }
    return false;
  }

  private static void logFailure(String requestId, String method, String path, RuntimeException e) {
    if (e instanceof ApiException api) {
      if (api.getStatus() >= 500) {
        log.error(
            "[{}] <- {} {} [{}]: {}", requestId, method, path, api.getStatus(), e.getMessage());
      } else {
        log.warn(
            "[{}] <- {} {} [{}]: {}", requestId, method, path, api.getStatus(), e.getMessage());
      }
    }
  }

  private static Duration backoff(int attempt, HttpClientConfig.RetryProperties cfg) {
    var base = cfg.getInitialBackoff().toMillis() * (1L << Math.min(attempt, 20));
    var capped = Math.min(base, cfg.getMaxBackoff().toMillis());
    var jitter = cfg.getJitter();
    var factor = 1 + jitter * (ThreadLocalRandom.current().nextDouble() * 2 - 1);
    return Duration.ofMillis(Math.max(0, Math.round(capped * factor)));
  }

  private static void sleep(Duration d) {
    try {
      Thread.sleep(d);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while backing off", ex);
    }
  }

  private static boolean isMethodRetryable(String method, HttpClientConfig.RetryProperties cfg) {
    return !cfg.isIdempotentOnly() || IDEMPOTENT_METHODS.contains(method);
  }

  /**
   * Only failures a later attempt could plausibly survive: the connection never landed, the call
   * timed out, or the far side reported a server-side problem. 4xx responses and malformed bodies
   * are deterministic - retrying them just burns the budget.
   */
  private static boolean isTransient(Throwable t) {
    if (t instanceof ApiConnectionException) {
      return true;
    }
    return t instanceof ApiException api && (api.getStatus() >= 500 || api.getStatus() == 408);
  }

  private static String resolveRequestId() {
    var id = MDC.get(REQUEST_ID_MDC_KEY);
    return id != null ? id : UUID.randomUUID().toString().replace("-", "").substring(0, 8);
  }
}
