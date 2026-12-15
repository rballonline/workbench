package com.tiltedev.springmvc.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApiKeyValidationResponse {

  private Instant validatedAt;
}
