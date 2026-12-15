package com.tiltedev.springmvc.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiltedev.springmvc.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class GatewayHeaderIntegrationTest extends AbstractIntegrationTest {

  @Autowired MockMvc mvc;

  @Test
  void cardIdHeaderAuthenticatesTheRequest() throws Exception {
    mvc.perform(get("/api/me").header("X-Card-Id", "bob"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("bob"));
  }

  @Test
  void noHeaderIs401() throws Exception {
    mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void unknownCardInHeaderIs401() throws Exception {
    mvc.perform(get("/api/me").header("X-Card-Id", "mallory")).andExpect(status().isUnauthorized());
  }

  @Test
  void headerCannotGrantMorePermissionsThanTheDatabase() throws Exception {
    mvc.perform(get("/api/admin/users").header("X-Card-Id", "bob").header("roles", "ADMIN"))
        .andExpect(status().isForbidden());
  }
}
