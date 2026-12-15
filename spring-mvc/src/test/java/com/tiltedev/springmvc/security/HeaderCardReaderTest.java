package com.tiltedev.springmvc.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class HeaderCardReaderTest {

  private final HeaderCardReader reader = new HeaderCardReader("X-Card-Id");

  private MockHttpServletRequest request(String header, String value) {
    var request = new MockHttpServletRequest("GET", "/api/me");
    if (header != null) {
      request.addHeader(header, value);
    }
    return request;
  }

  @Test
  void readsCardIdFromHeader() {
    assertThat(reader.readCardId(request("X-Card-Id", " bob "))).contains("bob");
  }

  @Test
  void headerNameIsCaseInsensitive() {
    assertThat(reader.readCardId(request("x-card-id", "bob"))).contains("bob");
  }

  @Test
  void missingHeaderMeansNoCard() {
    assertThat(reader.readCardId(request(null, null))).isEmpty();
  }

  @Test
  void blankHeaderMeansNoCard() {
    assertThat(reader.readCardId(request("X-Card-Id", " "))).isEmpty();
  }

  @Test
  void headerNameIsConfigurable() {
    assertThat(new HeaderCardReader("X-User").readCardId(request("X-User", "alice")))
        .contains("alice");
  }
}
