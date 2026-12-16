package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.exception.*;
import com.tiltedev.springmvc.filter.RequestLoggingFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(BindException.class)
  public ProblemDetail handleValidation(BindException ex) {
    Map<String, String> fieldErrors =
        ex.getBindingResult().getFieldErrors().stream()
            .collect(
                Collectors.toMap(
                    f -> f.getField(),
                    f -> f.getDefaultMessage() != null ? f.getDefaultMessage() : "invalid",
                    (a, b) -> a));
    ProblemDetail detail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
    detail.setProperty("errors", fieldErrors);
    return detail;
  }

  @ExceptionHandler(AccessDeniedException.class)
  ProblemDetail handleAccessDenied(AccessDeniedException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied");
  }

  @ExceptionHandler(ApiBadRequestException.class)
  public ProblemDetail handleBadRequest(ApiBadRequestException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
  }

  @ExceptionHandler(ApiNotFoundException.class)
  public ProblemDetail handleNotFound(ApiNotFoundException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  @ExceptionHandler(ApiUnauthorizedException.class)
  public ProblemDetail handleUnauthorized(ApiUnauthorizedException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
  }

  @ExceptionHandler(ApiForbiddenException.class)
  public ProblemDetail handleForbidden(ApiForbiddenException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
  }

  @ExceptionHandler(ApiTimeoutException.class)
  public ProblemDetail handleTimeout(ApiTimeoutException ex, HttpServletRequest request) {
    log.error("[{}], Upstream timeout: {}", requestId(request), ex.getMessage());
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.GATEWAY_TIMEOUT, "Upstream request timed out");
  }

  @ExceptionHandler({
    ApiConnectionException.class,
    ApiUnavailableException.class,
    ApiIncompleteResponseException.class
  })
  public ProblemDetail handleUpstreamFailure(RuntimeException ex, HttpServletRequest request) {
    log.error("[{}], Upstream failure: {}", requestId(request), ex.getMessage());
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Upstream service unavailable");
  }

  @ExceptionHandler(ApiServerException.class)
  public ProblemDetail handleApiServer(ApiServerException ex, HttpServletRequest request) {
    log.error(
        "[{}], Upstream server error [{}]: {}",
        requestId(request),
        ex.getStatus(),
        ex.getMessage());
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.INTERNAL_SERVER_ERROR, "Upstream server error");
  }

  @ExceptionHandler(Exception.class)
  public ProblemDetail handleGeneric(Exception ex, HttpServletRequest request) {
    log.error("[{}] Unhandled exception: {}", requestId(request), ex.getMessage(), ex);
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
  }

  private String requestId(HttpServletRequest request) {
    return (String) request.getAttribute(RequestLoggingFilter.REQUEST_ID_ATTRIBUTE);
  }
}
