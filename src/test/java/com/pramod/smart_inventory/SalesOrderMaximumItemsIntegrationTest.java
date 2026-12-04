package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
class SalesOrderMaximumItemsIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  @Autowired private StockMovementRepository stockMovementRepository;

  private Customer customer;
  private List<Product> products;

  @BeforeEach
  void setUp() {
    customer = new Customer();
    customer.setName("Maximum Items Test Customer");
    customer.setEmail("max-items-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    products = new ArrayList<>();

    for (int i = 0; i < 100; i++) {
      Product product = new Product();
      product.setSku("MAX-" + UUID.randomUUID().toString().substring(0, 8));
      product.setName("Maximum Items Product " + i);
      product.setDescription("Maximum items integration test");
      product.setPrice(new BigDecimal("100.00"));
      product.setQuantity(500);
      product.setMinimumStockLevel(3);
      product.setActive(true);

      products.add(product);
    }

    products = productRepository.saveAll(products);
  }

  @AfterEach
  void tearDown() {
    salesOrderRepository.deleteAll();
    stockMovementRepository.deleteAll();
    productRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  void shouldAcceptSalesOrderWithExactly100Items() {
    List<SalesOrderItemRequest> items = new ArrayList<>();

    for (Product product : products) {
      items.add(new SalesOrderItemRequest(product.getId(), 1));
    }

    SalesOrderRequest request =
        new SalesOrderRequest(customer.getId(), items, "Exactly 100 items integration test");

    var response = salesOrderService.createSalesOrder(request);

    assertEquals(1L, salesOrderRepository.count());
    assertEquals(100, response.items().size());
    assertEquals(new BigDecimal("10000.00"), response.totalAmount());

    for (Product product : products) {
      Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

      assertEquals(500, savedProduct.getQuantity());
    }

    assertEquals(0L, stockMovementRepository.count());
  }
}
