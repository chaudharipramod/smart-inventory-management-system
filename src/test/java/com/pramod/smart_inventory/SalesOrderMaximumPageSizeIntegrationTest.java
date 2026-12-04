package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.pramod.smart_inventory.service.SalesOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

@SpringBootTest
class SalesOrderMaximumPageSizeIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Test
  void shouldAcceptMaximumPageSizeOf100() {

    var result = salesOrderService.getAllSalesOrders(PageRequest.of(0, 100));

    assertNotNull(result);
    assertEquals(100, result.getSize());
    assertEquals(0, result.getNumber());
  }
}
