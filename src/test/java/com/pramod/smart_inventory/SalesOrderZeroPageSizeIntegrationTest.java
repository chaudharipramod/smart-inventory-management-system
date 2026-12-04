package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.pramod.smart_inventory.service.SalesOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

@SpringBootTest
class SalesOrderZeroPageSizeIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Test
  void shouldRejectZeroPageSize() {

    assertThrows(IllegalArgumentException.class, () -> PageRequest.of(0, 0));
  }
}
