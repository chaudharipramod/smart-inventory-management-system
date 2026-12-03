package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
class SalesOrderCancellationRollbackIntegrationTest {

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
    customer.setName("Cancellation Rollback Customer");
    customer.setEmail("rollback-" + uniqueId + "@example.com");
    customer.setActive(true);

    customer = customerRepository.saveAndFlush(customer);

    productA = createProduct("ROLL-A-" + uniqueId, "Cancellation Rollback Product A", 10);

    productB = createProduct("ROLL-B-" + uniqueId, "Cancellation Rollback Product B", 10);
  }

  @Test
  void shouldRollbackEntireCancellationWhenStockRestorationOverflows() {

    // STEP 1: Create an order containing both products.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(
                new SalesOrderItemRequest(productA.getId(), 2),
                new SalesOrderItemRequest(productB.getId(), 2)),
            "Cancellation rollback integration test");

    SalesOrderResponse createdOrder = salesOrderService.createSalesOrder(request);

    orderId = createdOrder.id();

    assertEquals(SalesOrderStatus.DRAFT, createdOrder.status());

    // STEP 2: Confirm the order and deduct stock.
    SalesOrderResponse confirmedOrder = salesOrderService.confirmSalesOrder(orderId);

    assertEquals(SalesOrderStatus.CONFIRMED, confirmedOrder.status());

    assertEquals(8, productRepository.findById(productA.getId()).orElseThrow().getQuantity());

    assertEquals(8, productRepository.findById(productB.getId()).orElseThrow().getQuantity());

    // STEP 3: Simulate a stock quantity at the integer limit.
    Product productAtLimit = productRepository.findById(productB.getId()).orElseThrow();

    productAtLimit.setQuantity(Integer.MAX_VALUE);
    productRepository.saveAndFlush(productAtLimit);

    // STEP 4: Attempt cancellation.
    // Product A restoration succeeds first.
    // Product B restoration causes Math.addExact() overflow.
    assertThrows(ArithmeticException.class, () -> salesOrderService.cancelSalesOrder(orderId));

    // STEP 5: Verify Product A restoration was rolled back.
    assertEquals(8, productRepository.findById(productA.getId()).orElseThrow().getQuantity());

    // STEP 6: Verify Product B remains at its integer limit.
    assertEquals(
        Integer.MAX_VALUE,
        productRepository.findById(productB.getId()).orElseThrow().getQuantity());

    // STEP 7: Verify order remains CONFIRMED.
    SalesOrder savedOrder = salesOrderRepository.findById(orderId).orElseThrow();

    assertEquals(SalesOrderStatus.CONFIRMED, savedOrder.getStatus());

    // STEP 8: Only the original STOCK_OUT movements should exist.
    List<StockMovement> movementsA =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productA.getId());

    List<StockMovement> movementsB =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productB.getId());

    assertEquals(1, movementsA.size());
    assertEquals(1, movementsB.size());

    assertEquals(MovementType.STOCK_OUT, movementsA.get(0).getMovementType());

    assertEquals(MovementType.STOCK_OUT, movementsB.get(0).getMovementType());
  }

  private Product createProduct(String sku, String name, int quantity) {

    Product product = new Product();

    product.setSku(sku);
    product.setName(name);
    product.setDescription("Cancellation rollback test product");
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
