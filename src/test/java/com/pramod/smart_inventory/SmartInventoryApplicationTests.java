package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SmartInventoryApplicationTests {

  @Autowired private DataSource dataSource;

  @Test
  void contextLoads() {}

  @Test
  void shouldUseH2DatabaseForTests() throws SQLException {
    try (Connection connection = dataSource.getConnection()) {

      String databaseUrl = connection.getMetaData().getURL();

      assertTrue(
          databaseUrl.startsWith("jdbc:h2:"),
          "Tests must use H2, but connected to: " + databaseUrl);
    }
  }
}
