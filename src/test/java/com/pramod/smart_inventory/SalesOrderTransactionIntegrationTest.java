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
class SalesOrderTransactionIntegrationTest {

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
    customer.setName("Integration Test Customer");
    customer.setEmail("test-" + uniqueId + "@example.com");
    customer.setActive(true);

    customer = customerRepository.saveAndFlush(customer);

    productA = createProduct("TEST-A-" + uniqueId, "Integration Product A", 10);

    productB = createProduct("TEST-B-" + uniqueId, "Integration Product B", 1);
  }

  @Test
  void shouldRollbackEntireOrderWhenSecondProductHasInsufficientStock() {

    // Arrange: Create an order containing two products.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(
                new SalesOrderItemRequest(productA.getId(), 2),
                new SalesOrderItemRequest(productB.getId(), 5)),
            "Transaction rollback integration test");

    SalesOrderResponse createdOrder = salesOrderService.createSalesOrder(request);

    orderId = createdOrder.id();

    assertNotNull(orderId);
    assertEquals(SalesOrderStatus.DRAFT, createdOrder.status());

    // Verify initial stock before confirmation.
    assertEquals(10, productRepository.findById(productA.getId()).orElseThrow().getQuantity());

    assertEquals(1, productRepository.findById(productB.getId()).orElseThrow().getQuantity());

    // Act: Product A can be deducted, but Product B cannot.
    assertThrows(
        IllegalArgumentException.class, () -> salesOrderService.confirmSalesOrder(orderId));

    // Assert: Product A's earlier deduction was rolled back.
    Product refreshedProductA = productRepository.findById(productA.getId()).orElseThrow();

    assertEquals(10, refreshedProductA.getQuantity());

    // Assert: Product B's stock remains unchanged.
    Product refreshedProductB = productRepository.findById(productB.getId()).orElseThrow();

    assertEquals(1, refreshedProductB.getQuantity());

    // Assert: Sales Order remains in DRAFT status.
    SalesOrder refreshedOrder = salesOrderRepository.findById(orderId).orElseThrow();

    assertEquals(SalesOrderStatus.DRAFT, refreshedOrder.getStatus());

    // Assert: No stock movements were committed.
    List<StockMovement> movementsA =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productA.getId());

    List<StockMovement> movementsB =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productB.getId());

    assertTrue(movementsA.isEmpty(), "Product A must not have a committed stock movement");

    assertTrue(movementsB.isEmpty(), "Product B must not have a committed stock movement");
  }

  private Product createProduct(String sku, String name, int quantity) {

    Product product = new Product();

    product.setSku(sku);
    product.setName(name);
    product.setDescription("Transaction integration test product");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(quantity);
    product.setMinimumStockLevel(0);
    product.setActive(true);

    return productRepository.saveAndFlush(product);
  }

  @AfterEach
  void cleanUp() {

    // Delete the order before deleting its referenced products.
    if (orderId != null) {
      salesOrderRepository.deleteById(orderId);
      salesOrderRepository.flush();
    }

    // Delete any movements belonging to the test products.
    if (productA != null && productA.getId() != null) {
      List<StockMovement> movements =
          stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productA.getId());

      stockMovementRepository.deleteAll(movements);
    }

    if (productB != null && productB.getId() != null) {
      List<StockMovement> movements =
          stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productB.getId());

      stockMovementRepository.deleteAll(movements);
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
