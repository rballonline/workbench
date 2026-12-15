package com.tiltedev.springmvc.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;

public interface CardReader {

  Optional<String> readCardId(HttpServletRequest request);
}
