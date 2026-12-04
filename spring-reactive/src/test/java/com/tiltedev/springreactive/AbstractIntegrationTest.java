package com.tiltedev.springreactive;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.mysql.MySQLContainer;

/**
 * Base for tests that boot the full app. One MySQL container is shared by every subclass, and the
 * properties the app requires at startup (but tests never use) are supplied here, once.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "restcountries-api-key=test")
@Tag("integration")
public abstract class AbstractIntegrationTest {

  @ServiceConnection static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

  static {
    MYSQL.start();
  }
}
