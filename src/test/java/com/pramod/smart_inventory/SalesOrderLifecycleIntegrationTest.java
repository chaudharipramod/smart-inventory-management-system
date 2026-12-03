package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
class SalesOrderLifecycleIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  @Autowired private StockMovementRepository stockMovementRepository;

  private Customer customer;
  private Product productA;
  private Product productB;
  private Long orderId;

  @BeforeEach
  void setUp() {

    String uniqueId = UUID.randomUUID().toString().substring(0, 8);

    customer = new Customer();
    customer.setName("Lifecycle Test Customer");
    customer.setEmail("lifecycle-" + uniqueId + "@example.com");
    customer.setActive(true);

    customer = customerRepository.saveAndFlush(customer);

    productA = createProduct("LIFE-A-" + uniqueId, "Lifecycle Product A", 10);

    productB = createProduct("LIFE-B-" + uniqueId, "Lifecycle Product B", 20);
  }

  @Test
  void shouldDeductStockOnConfirmationAndRestoreStockOnCancellation() {

    // STEP 1: Create a sales order.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(
                new SalesOrderItemRequest(productA.getId(), 2),
                new SalesOrderItemRequest(productB.getId(), 3)),
            "Sales order lifecycle integration test");

    SalesOrderResponse createdOrder = salesOrderService.createSalesOrder(request);

    orderId = createdOrder.id();

    assertNotNull(orderId);
    assertEquals(SalesOrderStatus.DRAFT, createdOrder.status());

    // STEP 2: Confirm the order.
    SalesOrderResponse confirmedOrder = salesOrderService.confirmSalesOrder(orderId);

    assertEquals(SalesOrderStatus.CONFIRMED, confirmedOrder.status());

    // Verify stock deduction.
    assertEquals(8, productRepository.findById(productA.getId()).orElseThrow().getQuantity());

    assertEquals(17, productRepository.findById(productB.getId()).orElseThrow().getQuantity());

    // STEP 3: Verify STOCK_OUT movements.
    List<StockMovement> movementsAAfterConfirmation =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productA.getId());

    List<StockMovement> movementsBAfterConfirmation =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productB.getId());

    assertEquals(1, movementsAAfterConfirmation.size());
    assertEquals(1, movementsBAfterConfirmation.size());

    assertEquals(MovementType.STOCK_OUT, movementsAAfterConfirmation.get(0).getMovementType());

    assertEquals(MovementType.STOCK_OUT, movementsBAfterConfirmation.get(0).getMovementType());

    // STEP 4: Cancel the confirmed order.
    SalesOrderResponse cancelledOrder = salesOrderService.cancelSalesOrder(orderId);

    assertEquals(SalesOrderStatus.CANCELLED, cancelledOrder.status());

    // STEP 5: Verify stock restoration.
    assertEquals(10, productRepository.findById(productA.getId()).orElseThrow().getQuantity());

    assertEquals(20, productRepository.findById(productB.getId()).orElseThrow().getQuantity());

    // STEP 6: Verify both STOCK_OUT and STOCK_IN movements.
    List<StockMovement> finalMovementsA =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productA.getId());

    List<StockMovement> finalMovementsB =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productB.getId());

    assertEquals(2, finalMovementsA.size());
    assertEquals(2, finalMovementsB.size());

    assertTrue(
        finalMovementsA.stream()
            .anyMatch(movement -> movement.getMovementType() == MovementType.STOCK_OUT));

    assertTrue(
        finalMovementsA.stream()
            .anyMatch(movement -> movement.getMovementType() == MovementType.STOCK_IN));

    assertTrue(
        finalMovementsB.stream()
            .anyMatch(movement -> movement.getMovementType() == MovementType.STOCK_OUT));

    assertTrue(
        finalMovementsB.stream()
            .anyMatch(movement -> movement.getMovementType() == MovementType.STOCK_IN));

    // STEP 7: Verify persisted order status.
    SalesOrder savedOrder = salesOrderRepository.findById(orderId).orElseThrow();

    assertEquals(SalesOrderStatus.CANCELLED, savedOrder.getStatus());
  }

  private Product createProduct(String sku, String name, int quantity) {

    Product product = new Product();

    product.setSku(sku);
    product.setName(name);
    product.setDescription("Lifecycle integration test product");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(quantity);
    product.setMinimumStockLevel(0);
    product.setActive(true);

    return productRepository.saveAndFlush(product);
  }

  @AfterEach
  void cleanUp() {

    if (orderId != null) {
      salesOrderRepository.deleteById(orderId);
      salesOrderRepository.flush();
    }

    if (productA != null && productA.getId() != null) {
      stockMovementRepository.deleteAll(
          stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productA.getId()));
    }

    if (productB != null && productB.getId() != null) {
      stockMovementRepository.deleteAll(
          stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productB.getId()));
    }

    stockMovementRepository.flush();

    if (productA != null && productA.getId() != null) {
      productRepository.deleteById(productA.getId());
    }

    if (productB != null && productB.getId() != null) {
      productRepository.deleteById(productB.getId());
    }

    if (customer != null && customer.getId() != null) {
      customerRepository.deleteById(customer.getId());
    }
  }
}
