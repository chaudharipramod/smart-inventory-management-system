package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.pramod.smart_inventory.entity.SalesOrderStatus;
import com.pramod.smart_inventory.service.SalesOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

@SpringBootTest
class SalesOrderCustomerStatusFilterInvalidCustomerIdIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Test
  void shouldRejectZeroCustomerId() {

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                salesOrderService.getOrdersByCustomerAndStatus(
                    0L, SalesOrderStatus.DRAFT, PageRequest.of(0, 10)));

    assertEquals("Customer ID must be positive", exception.getMessage());
  }
}
