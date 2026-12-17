package com.tiltedev.springmvc.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

class GatewayHeadersTest {

  private final GatewayHeaders headers =
      new GatewayHeaders(
          "X-User-Id", "X-First-Name", "X-Last-Name", "X-Display-Name", "X-Email", "X-Roles",
          new ObjectMapper());

  private MockHttpServletRequest exchange(String... nameValuePairs) {
    var request = new MockHttpServletRequest("GET", "/api/me");
    for (var i = 0; i < nameValuePairs.length; i += 2) {
      request.addHeader(nameValuePairs[i], nameValuePairs[i + 1]);
    }
    return request;
  }

  @Test
  void readsEveryField() {
    var user =
        headers
            .read(
                exchange(
                    "X-User-Id", " bob ",
                    "X-First-Name", "Bob",
                    "X-Last-Name", "Viewer",
                    "X-Display-Name", "Bob V",
                    "x-email", "bob@example.com",
                    "X-Roles", "[\"VIEWER\", \"EDITOR\"]"))
            .orElseThrow();

    assertThat(user)
        .isEqualTo(
            new GatewayUser(
                "bob",
                "Bob",
                "Viewer",
                "Bob V",
                "bob@example.com",
                Set.of("VIEWER", "EDITOR")));
  }

  @Test
  void onlyUserIdIsRequired() {
    var user = headers.read(exchange("X-User-Id", "bob")).orElseThrow();

    assertThat(user.userId()).isEqualTo("bob");
    assertThat(user.email()).isNull();
    assertThat(user.roles()).isEmpty();
  }

  @Test
  void missingOrBlankUserIdMeansNoUser() {
    assertThat(headers.read(exchange())).isEmpty();
    assertThat(headers.read(exchange("X-User-Id", " "))).isEmpty();
  }

  @Test
  void headerNamesAreConfigurable() {
    var custom = new GatewayHeaders("user-id", "f", "l", "d", "e", "r", new ObjectMapper());

    assertThat(custom.read(exchange("user-id", "alice")).orElseThrow().userId()).isEqualTo("alice");
  }

  private Set<String> rolesOf(String value) {
    return headers.read(exchange("X-User-Id", "bob", "X-Roles", value)).orElseThrow().roles();
  }

  @Test
  void singleQuotedRole() {
    assertThat(rolesOf("[\"Admin\"]")).containsExactly("Admin");
  }

  @Test
  void multipleRolesWithWhitespaceInsideAndOutsideQuotes() {
    assertThat(rolesOf("[ \"Role 1 \", \" Role 2\", \" Role 3 \", \"Role 4\"  ]"))
        .containsExactlyInAnyOrder("Role 1", "Role 2", "Role 3", "Role 4");
  }

  @Test
  void duplicatesCollapse() {
    assertThat(rolesOf("[\"A\",\"A\", \" A \"]")).containsExactly("A");
  }

  @Test
  void blankAndNullElementsAreDropped() {
    assertThat(rolesOf("[\"Admin\", \"\", \"  \", null]")).containsExactly("Admin");
  }

  @Test
  void emptyArrayIsNoRoles() {
    assertThat(rolesOf("[]")).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Admin",
        "[Admin]",
        "[Admin,AnotherRole]",
        "Admin,Other",
        "\"Admin\"",
        "[\"Admin\"",
        "{\"roles\":[\"Admin\"]}",
        "null",
        "",
        "  "
      })
  void anythingThatIsNotAJsonStringArrayIsNoRoles(String value) {
    assertThat(rolesOf(value)).isEmpty();
  }

  @Test
  void missingRolesHeaderIsNoRoles() {
    assertThat(headers.read(exchange("X-User-Id", "bob")).orElseThrow().roles()).isEmpty();
  }
}
