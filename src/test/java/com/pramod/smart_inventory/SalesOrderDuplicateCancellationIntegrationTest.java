package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.dto.SalesOrderResponse;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.MovementType;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.SalesOrder;
import com.pramod.smart_inventory.entity.SalesOrderStatus;
import com.pramod.smart_inventory.entity.StockMovement;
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
class SalesOrderDuplicateCancellationIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  @Autowired private StockMovementRepository stockMovementRepository;

  private Customer customer;
  private Product product;
  private Long orderId;

  @BeforeEach
  void setUp() {

    String uniqueId = UUID.randomUUID().toString().substring(0, 8);

    customer = new Customer();
    customer.setName("Duplicate Cancellation Customer");
    customer.setEmail("duplicate-" + uniqueId + "@example.com");
    customer.setActive(true);

    customer = customerRepository.saveAndFlush(customer);

    product = new Product();
    product.setSku("DUP-" + uniqueId);
    product.setName("Duplicate Cancellation Product");
    product.setDescription("Duplicate cancellation integration test");
    product.setPrice(new BigDecimal("150.00"));
    product.setQuantity(10);
    product.setMinimumStockLevel(0);
    product.setActive(true);

    product = productRepository.saveAndFlush(product);
  }

  @Test
  void shouldNotRestoreStockTwiceWhenOrderIsCancelledAgain() {

    // STEP 1: Create a sales order for 2 units.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 2)),
            "Duplicate cancellation integration test");

    SalesOrderResponse createdOrder = salesOrderService.createSalesOrder(request);

    orderId = createdOrder.id();

    assertEquals(SalesOrderStatus.DRAFT, createdOrder.status());

    // STEP 2: Confirm the order.
    SalesOrderResponse confirmedOrder = salesOrderService.confirmSalesOrder(orderId);

    assertEquals(SalesOrderStatus.CONFIRMED, confirmedOrder.status());

    // Stock: 10 -> 8.
    assertEquals(8, productRepository.findById(product.getId()).orElseThrow().getQuantity());

    // STEP 3: Cancel the order for the first time.
    SalesOrderResponse cancelledOrder = salesOrderService.cancelSalesOrder(orderId);

    assertEquals(SalesOrderStatus.CANCELLED, cancelledOrder.status());

    // Stock: 8 -> 10.
    assertEquals(10, productRepository.findById(product.getId()).orElseThrow().getQuantity());

    // STEP 4: Verify exactly two movements exist.
    List<StockMovement> movementsAfterFirstCancellation =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(product.getId());

    assertEquals(2, movementsAfterFirstCancellation.size());

    assertTrue(
        movementsAfterFirstCancellation.stream()
            .anyMatch(m -> m.getMovementType() == MovementType.STOCK_OUT));

    assertTrue(
        movementsAfterFirstCancellation.stream()
            .anyMatch(m -> m.getMovementType() == MovementType.STOCK_IN));

    // STEP 5: Attempt cancellation for the second time.
    assertThrows(IllegalStateException.class, () -> salesOrderService.cancelSalesOrder(orderId));

    // STEP 6: Verify stock remains unchanged at 10.
    assertEquals(10, productRepository.findById(product.getId()).orElseThrow().getQuantity());

    // STEP 7: Verify no additional movements were created.
    List<StockMovement> finalMovements =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(product.getId());

    assertEquals(2, finalMovements.size());

    // STEP 8: Verify order remains CANCELLED.
    SalesOrder savedOrder = salesOrderRepository.findById(orderId).orElseThrow();

    assertEquals(SalesOrderStatus.CANCELLED, savedOrder.getStatus());
  }

  @AfterEach
  void cleanUp() {

    if (orderId != null) {
      salesOrderRepository.deleteById(orderId);
      salesOrderRepository.flush();
    }

    if (product != null && product.getId() != null) {

      List<StockMovement> movements =
          stockMovementRepository.findByProductIdOrderByCreatedAtDesc(product.getId());

      stockMovementRepository.deleteAll(movements);
      stockMovementRepository.flush();

      productRepository.deleteById(product.getId());
    }

    if (customer != null && customer.getId() != null) {
      customerRepository.deleteById(customer.getId());
    }
  }
}
