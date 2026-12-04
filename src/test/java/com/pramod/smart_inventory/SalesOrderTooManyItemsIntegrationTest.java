package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.repository.CustomerRepository;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.SalesOrderRepository;
import com.pramod.smart_inventory.repository.StockMovementRepository;
import com.pramod.smart_inventory.service.SalesOrderService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SalesOrderTooManyItemsIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  @Autowired private StockMovementRepository stockMovementRepository;

  private Customer customer;
  private Product product;

  @BeforeEach
  void setUp() {
    customer = new Customer();
    customer.setName("Too Many Items Test Customer");
    customer.setEmail("too-many-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("TMI-" + UUID.randomUUID().toString().substring(0, 8));
    product.setName("Too Many Items Test Product");
    product.setDescription("Too many items integration test");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(500);
    product.setMinimumStockLevel(3);
    product.setActive(true);
    product = productRepository.save(product);
  }

  @AfterEach
  void tearDown() {
    salesOrderRepository.deleteAll();
    stockMovementRepository.deleteAll();
    productRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  void shouldRejectSalesOrderWithMoreThan100Items() {
    List<SalesOrderItemRequest> items = new ArrayList<>();

    for (int i = 0; i < 101; i++) {
      items.add(new SalesOrderItemRequest(product.getId() + i, 1));
    }

    SalesOrderRequest request =
        new SalesOrderRequest(customer.getId(), items, "Too many items integration test");

    assertThrows(IllegalArgumentException.class, () -> salesOrderService.createSalesOrder(request));

    assertEquals(0L, salesOrderRepository.count());

    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(500, savedProduct.getQuantity());
    assertEquals(0L, stockMovementRepository.count());
  }
}
