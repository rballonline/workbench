package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.model.response.IssResponse;
import com.tiltedev.springmvc.model.result.IssApiResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class IssService {

  private final BlockingHttpClient httpClient;
  private final RestClient issRestClient;

  public IssResponse getCurrentPosition() {
    var result = httpClient.get(issRestClient, "/iss-now.json", IssApiResult.class, uri -> {});
    return IssResponse.builder()
        .latitude(Double.parseDouble(result.getIssPosition().getLatitude()))
        .longitude(Double.parseDouble(result.getIssPosition().getLongitude()))
        .timestamp(result.getTimestamp())
        .build();
  }
}
