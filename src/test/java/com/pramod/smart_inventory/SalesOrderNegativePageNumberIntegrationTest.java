package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

@SpringBootTest
class SalesOrderNegativePageNumberIntegrationTest {

  @Test
  void shouldRejectNegativePageNumber() {

    assertThrows(IllegalArgumentException.class, () -> PageRequest.of(-1, 10));
  }
}
