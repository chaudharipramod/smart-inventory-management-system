package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.repository.CustomerRepository;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.SalesOrderRepository;
import com.pramod.smart_inventory.repository.StockMovementRepository;
import com.pramod.smart_inventory.service.SalesOrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SalesOrderNullRequestIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  @Autowired private StockMovementRepository stockMovementRepository;

  @AfterEach
  void tearDown() {
    salesOrderRepository.deleteAll();
    stockMovementRepository.deleteAll();
    productRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  void shouldRejectNullSalesOrderRequest() {

    SalesOrderRequest request = null;

    assertThrows(IllegalArgumentException.class, () -> salesOrderService.createSalesOrder(request));

    assertEquals(0L, salesOrderRepository.count());
    assertEquals(0L, stockMovementRepository.count());
  }
}
