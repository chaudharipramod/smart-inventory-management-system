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
class SalesOrderInactiveProductIntegrationTest {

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
    customer.setName("Inactive Product Customer");
    customer.setEmail("inactive-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("INACTIVE-" + UUID.randomUUID());
    product.setName("Product To Deactivate");
    product.setDescription("Inactive product integration test");
    product.setPrice(new BigDecimal("75.00"));
    product.setQuantity(10);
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
  void shouldRejectConfirmationWhenProductBecomesInactive() {

    // Create a draft order while the product is active.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 3)),
            "Inactive product confirmation test");

    SalesOrderResponse order = salesOrderService.createSalesOrder(request);

    assertNotNull(order);
    assertEquals(SalesOrderStatus.DRAFT, order.status());

    // Deactivate the product after creating the draft order.
    product.setActive(false);
    productRepository.saveAndFlush(product);

    // Confirmation must fail for an inactive product.
    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> salesOrderService.confirmSalesOrder(order.id()));

    assertTrue(
        exception.getMessage().toLowerCase().contains("inactive"),
        "Expected an inactive product validation message");

    // The order must remain DRAFT.
    SalesOrderResponse savedOrder = salesOrderService.getSalesOrderById(order.id());

    assertEquals(SalesOrderStatus.DRAFT, savedOrder.status());

    // Product must remain inactive and stock must remain unchanged.
    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(false, savedProduct.getActive());
    assertEquals(10, savedProduct.getQuantity());

    // No stock movement should be committed.
    assertEquals(0L, stockMovementRepository.count());
  }
}
