package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.dto.SalesOrderResponse;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.SalesOrderStatus;
import com.pramod.smart_inventory.repository.CustomerRepository;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.SalesOrderRepository;
import com.pramod.smart_inventory.repository.StockMovementRepository;
import com.pramod.smart_inventory.service.SalesOrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SalesOrderInsufficientStockIntegrationTest {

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
    customer.setName("Insufficient Stock Customer");
    customer.setEmail("stock-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("INSUFFICIENT-" + UUID.randomUUID());
    product.setName("Limited Stock Product");
    product.setDescription("Insufficient stock integration test");
    product.setPrice(new BigDecimal("50.00"));
    product.setQuantity(5);
    product.setMinimumStockLevel(2);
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
  void shouldRejectConfirmationWhenStockIsInsufficient() {

    // Available stock is 5, but the order requests 8.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 8)),
            "Insufficient stock confirmation test");

    // Draft order creation should succeed.
    SalesOrderResponse order = salesOrderService.createSalesOrder(request);

    assertNotNull(order);
    assertEquals(SalesOrderStatus.DRAFT, order.status());

    // Confirmation should fail because only 5 units are available.
    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> salesOrderService.confirmSalesOrder(order.id()));

    assertTrue(exception.getMessage().contains("Insufficient stock"));

    // The persisted order must remain in DRAFT status.
    SalesOrderResponse savedOrder = salesOrderService.getSalesOrderById(order.id());

    assertEquals(SalesOrderStatus.DRAFT, savedOrder.status());

    // Product stock must remain unchanged.
    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(5, savedProduct.getQuantity());

    // Failed confirmation must not commit any stock movement.
    assertEquals(0L, stockMovementRepository.count());
  }
}
