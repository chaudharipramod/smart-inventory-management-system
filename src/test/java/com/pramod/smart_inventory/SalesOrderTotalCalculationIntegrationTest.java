package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.dto.SalesOrderResponse;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.repository.CustomerRepository;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.SalesOrderRepository;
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
class SalesOrderTotalCalculationIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  private Customer customer;
  private Product productA;
  private Product productB;
  private Product productC;

  @BeforeEach
  void setUp() {
    customer = new Customer();
    customer.setName("Total Calculation Customer");
    customer.setEmail("total-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    productA = createProduct("Product A", "25.50");
    productB = createProduct("Product B", "100.00");
    productC = createProduct("Product C", "12.75");
  }

  private Product createProduct(String name, String price) {
    Product product = new Product();
    product.setSku("TOTAL-" + UUID.randomUUID());
    product.setName(name);
    product.setDescription("Total calculation integration test");
    product.setPrice(new BigDecimal(price));
    product.setQuantity(100);
    product.setMinimumStockLevel(5);
    product.setActive(true);

    return productRepository.save(product);
  }

  @AfterEach
  void tearDown() {
    salesOrderRepository.deleteAll();
    productRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  void shouldCalculateCorrectLineTotalsAndGrandTotal() {

    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(
                new SalesOrderItemRequest(productA.getId(), 2),
                new SalesOrderItemRequest(productB.getId(), 3),
                new SalesOrderItemRequest(productC.getId(), 4)),
            "Multiple product total calculation test");

    SalesOrderResponse order = salesOrderService.createSalesOrder(request);

    assertNotNull(order);
    assertEquals(3, order.items().size());

    // Product A: 25.50 x 2 = 51.00
    assertEquals(new BigDecimal("51.00"), order.items().get(0).lineTotal());

    // Product B: 100.00 x 3 = 300.00
    assertEquals(new BigDecimal("300.00"), order.items().get(1).lineTotal());

    // Product C: 12.75 x 4 = 51.00
    assertEquals(new BigDecimal("51.00"), order.items().get(2).lineTotal());

    // Grand total: 51.00 + 300.00 + 51.00 = 402.00
    assertEquals(new BigDecimal("402.00"), order.totalAmount());

    SalesOrderResponse fetchedOrder = salesOrderService.getSalesOrderById(order.id());

    assertEquals(new BigDecimal("402.00"), fetchedOrder.totalAmount());

    assertEquals(3, fetchedOrder.items().size());

    assertEquals(new BigDecimal("25.50"), fetchedOrder.items().get(0).unitPrice());

    assertEquals(new BigDecimal("100.00"), fetchedOrder.items().get(1).unitPrice());

    assertEquals(new BigDecimal("12.75"), fetchedOrder.items().get(2).unitPrice());
  }
}
