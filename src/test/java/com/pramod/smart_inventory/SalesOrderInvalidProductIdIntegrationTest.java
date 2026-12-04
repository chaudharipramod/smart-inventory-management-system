package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.repository.CustomerRepository;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.SalesOrderRepository;
import com.pramod.smart_inventory.repository.StockMovementRepository;
import com.pramod.smart_inventory.service.SalesOrderService;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SalesOrderInvalidProductIdIntegrationTest {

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
    customer.setName("Invalid Product ID Customer");
    customer.setEmail("invalid-product-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("IPI-" + UUID.randomUUID().toString().substring(0, 8));
    product.setName("Invalid Product ID Test Product");
    product.setDescription("Invalid product ID integration test");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(20);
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
  void shouldRejectSalesOrderWithInvalidProductId() {

    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(0L, 2)),
            "Invalid product ID integration test");

    // Invalid product ID must throw EntityNotFoundException.
    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class, () -> salesOrderService.createSalesOrder(request));

    assertTrue(exception.getMessage().contains("Product not found"));

    // No sales order should be saved.
    assertEquals(0L, salesOrderRepository.count());

    // Product stock must remain unchanged.
    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(20, savedProduct.getQuantity());

    // No stock movement should be created.
    assertEquals(0L, stockMovementRepository.count());
  }
}
