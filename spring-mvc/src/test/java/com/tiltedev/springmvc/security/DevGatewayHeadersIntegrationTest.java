package com.tiltedev.springmvc.security;

import static com.tiltedev.springmvc.support.GatewayUsers.asUser;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiltedev.springmvc.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@ActiveProfiles("local")
@TestPropertySource(
    properties = {
      "app.auth.dev-user.id=alice",
      "app.auth.dev-user.first-name=Alice",
      "app.auth.dev-user.last-name=Admin",
      "app.auth.dev-user.display-name=Alice Admin",
      "app.auth.dev-user.email=alice@example.com",
      "app.auth.dev-user.roles=ADMIN"
    })
class DevGatewayHeadersIntegrationTest extends AbstractIntegrationTest {

  @Autowired MockMvc mvc;

  @Test
  void headerlessRequestRunsAsDevUser() throws Exception {
    mvc.perform(get("/api/me"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("alice"));
  }

  @Test
  void explicitHeadersWin() throws Exception {
    mvc.perform(get("/api/me").with(asUser("bob", "VIEWER")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("bob"));
  }
}
