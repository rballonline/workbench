package com.tiltedev.springreactive.model.result;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CountryApiV5Result {

  private Payload data;

  @Data
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Payload {
    private List<CountryApiResult> objects;
  }
}
