package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
class SalesOrderCancelDraftIntegrationTest {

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
    customer.setName("Draft Cancellation Customer");
    customer.setEmail("draft-cancel-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("DRAFT-CANCEL-" + UUID.randomUUID());
    product.setName("Draft Cancellation Product");
    product.setDescription("Draft cancellation integration test");
    product.setPrice(new BigDecimal("80.00"));
    product.setQuantity(15);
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
  void shouldCancelDraftOrderWithoutChangingStock() {

    // Create a draft order for 5 units.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 5)),
            "Draft cancellation integration test");

    SalesOrderResponse order = salesOrderService.createSalesOrder(request);

    assertNotNull(order);
    assertEquals(SalesOrderStatus.DRAFT, order.status());

    // Stock must remain unchanged because the order is still a draft.
    Product beforeCancellation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(15, beforeCancellation.getQuantity());
    assertEquals(0L, stockMovementRepository.count());

    // Cancel the draft order.
    salesOrderService.cancelSalesOrder(order.id());

    // Verify that the order is now cancelled.
    SalesOrderResponse cancelledOrder = salesOrderService.getSalesOrderById(order.id());

    assertEquals(SalesOrderStatus.CANCELLED, cancelledOrder.status());

    // Stock must still remain unchanged.
    Product afterCancellation = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(15, afterCancellation.getQuantity());

    // No stock movements should have been created.
    assertEquals(0L, stockMovementRepository.count());
  }
}
