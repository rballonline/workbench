package com.tiltedev.springmvc.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class HeaderCardReader implements CardReader {

  private final String header;

  public HeaderCardReader(@Value("${app.auth.card-id-header:X-Card-Id}") String header) {
    this.header = header;
  }

  @Override
  public Optional<String> readCardId(HttpServletRequest request) {
    var value = request.getHeader(header);
    return value == null || value.isBlank() ? Optional.empty() : Optional.of(value.trim());
  }
}
