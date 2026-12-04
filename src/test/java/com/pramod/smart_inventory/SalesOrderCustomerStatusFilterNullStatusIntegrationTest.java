package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.pramod.smart_inventory.service.SalesOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

@SpringBootTest
class SalesOrderCustomerStatusFilterNullStatusIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Test
  void shouldRejectNullStatus() {

    assertThrows(
        IllegalArgumentException.class,
        () -> salesOrderService.getOrdersByCustomerAndStatus(1L, null, PageRequest.of(0, 10)));
  }
}
