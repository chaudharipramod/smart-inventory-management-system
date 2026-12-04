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
class SalesOrderPriceSnapshotIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  private Customer customer;
  private Product product;

  @BeforeEach
  void setUp() {
    customer = new Customer();
    customer.setName("Snapshot Test Customer");
    customer.setEmail("snapshot-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("SNAP-" + UUID.randomUUID());
    product.setName("Snapshot Test Product");
    product.setDescription("Product for price snapshot testing");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(10);
    product.setMinimumStockLevel(2);
    product.setActive(true);
    product = productRepository.save(product);
  }

  @AfterEach
  void tearDown() {
    salesOrderRepository.deleteAll();
    productRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  void shouldPreserveOriginalProductPriceWhenProductPriceChanges() {
    // Create an order when product price is 100.00.
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 2)),
            "Price snapshot integration test");

    SalesOrderResponse createdOrder = salesOrderService.createSalesOrder(request);

    assertNotNull(createdOrder);
    assertEquals(new BigDecimal("200.00"), createdOrder.totalAmount());
    assertEquals(1, createdOrder.items().size());

    assertEquals(new BigDecimal("100.00"), createdOrder.items().get(0).unitPrice());

    assertEquals(new BigDecimal("200.00"), createdOrder.items().get(0).lineTotal());

    // Change the current product price to 150.00.
    product.setPrice(new BigDecimal("150.00"));
    productRepository.saveAndFlush(product);

    // Fetch the order again.
    SalesOrderResponse fetchedOrder = salesOrderService.getSalesOrderById(createdOrder.id());

    // The order must retain its original price snapshot.
    assertEquals(new BigDecimal("200.00"), fetchedOrder.totalAmount());

    assertEquals(new BigDecimal("100.00"), fetchedOrder.items().get(0).unitPrice());

    assertEquals(new BigDecimal("200.00"), fetchedOrder.items().get(0).lineTotal());

    // The product itself must have the updated price.
    Product updatedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(new BigDecimal("150.00"), updatedProduct.getPrice());
  }
}
