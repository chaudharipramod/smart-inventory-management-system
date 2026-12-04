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
class SalesOrderCancelConfirmedIntegrationTest {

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
    customer.setName("Confirmed Cancellation Customer");
    customer.setEmail("confirmed-cancel-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("SC-" + UUID.randomUUID().toString().substring(0, 8));
    product.setName("Confirmed Cancellation Product");
    product.setDescription("Confirmed cancellation integration test");
    product.setPrice(new BigDecimal("150.00"));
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
  void shouldRestoreStockWhenConfirmedOrderIsCancelled() {

    // Create a draft order for 5 units.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 5)),
            "Confirmed cancellation integration test");

    SalesOrderResponse order = salesOrderService.createSalesOrder(request);

    assertNotNull(order);
    assertEquals(SalesOrderStatus.DRAFT, order.status());

    // Confirm the order: stock decreases from 20 to 15.
    salesOrderService.confirmSalesOrder(order.id());

    Product afterConfirmation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(15, afterConfirmation.getQuantity());

    // Verify the first stock movement.
    assertEquals(1L, stockMovementRepository.count());

    // Cancel the confirmed order.
    salesOrderService.cancelSalesOrder(order.id());

    // Stock must be restored from 15 to 20.
    Product afterCancellation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(20, afterCancellation.getQuantity());

    // Verify the final order status.
    SalesOrderResponse cancelledOrder = salesOrderService.getSalesOrderById(order.id());

    assertEquals(SalesOrderStatus.CANCELLED, cancelledOrder.status());

    // Exactly two movements should exist.
    assertEquals(2L, stockMovementRepository.count());

    // A second cancellation must be rejected.
    assertThrows(IllegalStateException.class, () -> salesOrderService.cancelSalesOrder(order.id()));

    // Stock and movement count must remain unchanged.
    Product finalProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(20, finalProduct.getQuantity());
    assertEquals(2L, stockMovementRepository.count());
  }
}
