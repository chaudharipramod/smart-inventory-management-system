package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
class SalesOrderDuplicateConfirmationIntegrationTest {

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
    customer.setName("Duplicate Confirmation Customer");
    customer.setEmail("duplicate-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("DUPLICATE-" + UUID.randomUUID());
    product.setName("Duplicate Confirmation Product");
    product.setDescription("Duplicate confirmation integration test");
    product.setPrice(new BigDecimal("100.00"));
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
  void shouldNotDeductStockTwiceWhenOrderIsConfirmedAgain() {

    // Create a draft order for 3 units.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 3)),
            "Duplicate confirmation integration test");

    SalesOrderResponse order = salesOrderService.createSalesOrder(request);

    assertNotNull(order);
    assertEquals(SalesOrderStatus.DRAFT, order.status());

    // First confirmation: stock should decrease from 10 to 7.
    salesOrderService.confirmSalesOrder(order.id());

    Product afterFirstConfirmation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(7, afterFirstConfirmation.getQuantity());

    // Exactly one stock movement should exist.
    assertEquals(1L, stockMovementRepository.count());

    // Second confirmation must be rejected.
    assertThrows(
        IllegalStateException.class, () -> salesOrderService.confirmSalesOrder(order.id()));

    // Stock must remain 7 after the rejected confirmation.
    Product afterSecondConfirmation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(7, afterSecondConfirmation.getQuantity());

    // No additional stock movement should be created.
    assertEquals(1L, stockMovementRepository.count());

    // The order must remain CONFIRMED.
    SalesOrderResponse savedOrder = salesOrderService.getSalesOrderById(order.id());

    assertEquals(SalesOrderStatus.CONFIRMED, savedOrder.status());
  }
}
