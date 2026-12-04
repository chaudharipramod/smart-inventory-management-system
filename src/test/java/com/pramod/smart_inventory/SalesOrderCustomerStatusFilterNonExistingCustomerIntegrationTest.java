package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.pramod.smart_inventory.entity.SalesOrderStatus;
import com.pramod.smart_inventory.service.SalesOrderService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

@SpringBootTest
class SalesOrderCustomerStatusFilterNonExistingCustomerIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Test
  void shouldRejectNonExistingCustomerId() {

    assertThrows(
        EntityNotFoundException.class,
        () ->
            salesOrderService.getOrdersByCustomerAndStatus(
                999999L, SalesOrderStatus.DRAFT, PageRequest.of(0, 10)));
  }
}
