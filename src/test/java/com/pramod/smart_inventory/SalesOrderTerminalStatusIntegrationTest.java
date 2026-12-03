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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SalesOrderTerminalStatusIntegrationTest {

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
    customer.setName("Terminal Status Customer");
    customer.setEmail("terminal-" + uniqueId + "@example.com");
    customer.setActive(true);

    customer = customerRepository.saveAndFlush(customer);

    product = new Product();
    product.setSku("TERM-" + uniqueId);
    product.setName("Terminal Status Product");
    product.setDescription("Terminal status integration test");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(10);
    product.setMinimumStockLevel(0);
    product.setActive(true);

    product = productRepository.saveAndFlush(product);
  }

  @ParameterizedTest
  @EnumSource(
      value = SalesOrderStatus.class,
      names = {"SHIPPED", "DELIVERED"})
  void shouldNotCancelShippedOrDeliveredOrder(SalesOrderStatus terminalStatus) {

    // STEP 1: Create an order for 2 units.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 2)),
            "Terminal status integration test");

    SalesOrderResponse createdOrder = salesOrderService.createSalesOrder(request);

    orderId = createdOrder.id();

    assertEquals(SalesOrderStatus.DRAFT, createdOrder.status());

    // STEP 2: Confirm the order and deduct stock.
    SalesOrderResponse confirmedOrder = salesOrderService.confirmSalesOrder(orderId);

    assertEquals(SalesOrderStatus.CONFIRMED, confirmedOrder.status());

    assertEquals(8, productRepository.findById(product.getId()).orElseThrow().getQuantity());

    // STEP 3: Simulate a later shipping/delivery status.
    SalesOrder savedOrder = salesOrderRepository.findById(orderId).orElseThrow();

    savedOrder.setStatus(terminalStatus);
    salesOrderRepository.saveAndFlush(savedOrder);

    // STEP 4: Verify cancellation is rejected.
    assertThrows(IllegalStateException.class, () -> salesOrderService.cancelSalesOrder(orderId));

    // STEP 5: Verify stock remains unchanged.
    assertEquals(8, productRepository.findById(product.getId()).orElseThrow().getQuantity());

    // STEP 6: Verify the terminal status remains unchanged.
    SalesOrder refreshedOrder = salesOrderRepository.findById(orderId).orElseThrow();

    assertEquals(terminalStatus, refreshedOrder.getStatus());

    // STEP 7: Verify no additional stock movements exist.
    List<StockMovement> movements =
        stockMovementRepository.findByProductIdOrderByCreatedAtDesc(product.getId());

    assertEquals(1, movements.size());

    assertEquals(MovementType.STOCK_OUT, movements.get(0).getMovementType());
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
