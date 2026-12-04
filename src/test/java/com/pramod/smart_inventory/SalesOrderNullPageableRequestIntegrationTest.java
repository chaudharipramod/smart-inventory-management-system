package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pramod.smart_inventory.service.SalesOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SalesOrderNullPageableRequestIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Test
  void shouldRejectNullPageable() {

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> salesOrderService.getAllSalesOrders(null));

    assertTrue(exception.getMessage().contains("A paginated request is required."));
  }
}
