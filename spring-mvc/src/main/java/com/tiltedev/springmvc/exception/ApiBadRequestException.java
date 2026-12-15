package com.tiltedev.springmvc.exception;

public class ApiBadRequestException extends ApiException {
  public ApiBadRequestException(String url, String message) {
    super(400, url, message);
  }
}
