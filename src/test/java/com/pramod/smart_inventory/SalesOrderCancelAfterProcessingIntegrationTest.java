package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.dto.SalesOrderResponse;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.SalesOrder;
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
class SalesOrderCancelAfterProcessingIntegrationTest {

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
    customer.setName("Processing Cancellation Customer");
    customer.setEmail("processing-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("PROCESSING-" + UUID.randomUUID());
    product.setName("Processing Cancellation Product");
    product.setDescription("Processing cancellation integration test");
    product.setPrice(new BigDecimal("120.00"));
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
  void shouldRestoreStockWhenProcessingOrderIsCancelled() {

    // Create a draft order for 3 units.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 3)),
            "Processing cancellation integration test");

    SalesOrderResponse order = salesOrderService.createSalesOrder(request);

    assertNotNull(order);
    assertEquals(SalesOrderStatus.DRAFT, order.status());

    // Confirm the order: stock decreases from 10 to 7.
    salesOrderService.confirmSalesOrder(order.id());

    Product afterConfirmation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(7, afterConfirmation.getQuantity());
    assertEquals(1L, stockMovementRepository.count());

    // Simulate the order moving into PROCESSING status.
    SalesOrder savedOrder = salesOrderRepository.findById(order.id()).orElseThrow();

    savedOrder.setStatus(SalesOrderStatus.PROCESSING);
    salesOrderRepository.saveAndFlush(savedOrder);

    // Cancel the processing order.
    salesOrderService.cancelSalesOrder(order.id());

    // Stock must be restored from 7 to 10.
    Product afterCancellation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(10, afterCancellation.getQuantity());

    // The order must now be CANCELLED.
    SalesOrderResponse cancelledOrder = salesOrderService.getSalesOrderById(order.id());

    assertEquals(SalesOrderStatus.CANCELLED, cancelledOrder.status());

    // One STOCK_OUT and one STOCK_IN movement must exist.
    assertEquals(2L, stockMovementRepository.count());
  }
}
