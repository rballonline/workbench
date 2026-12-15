package com.tiltedev.springmvc.exception;

public class ApiServerException extends ApiException {
  public ApiServerException(int status, String url, String message) {
    super(status, url, message);
  }
}
