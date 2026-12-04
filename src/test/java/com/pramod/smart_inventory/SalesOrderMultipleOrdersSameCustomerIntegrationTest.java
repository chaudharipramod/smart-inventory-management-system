package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.Product;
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
class SalesOrderMultipleOrdersSameCustomerIntegrationTest {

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
    customer.setName("Multiple Orders Test Customer");
    customer.setEmail("multiple-orders-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("MOC-" + UUID.randomUUID().toString().substring(0, 8));
    product.setName("Multiple Orders Test Product");
    product.setDescription("Multiple orders integration test");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(50);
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
  void shouldAllowMultipleDraftOrdersForSameCustomer() {
    SalesOrderRequest firstRequest =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 2)),
            "First draft order");

    SalesOrderRequest secondRequest =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), 3)),
            "Second draft order");

    var firstResponse = salesOrderService.createSalesOrder(firstRequest);
    var secondResponse = salesOrderService.createSalesOrder(secondRequest);

    assertEquals(2L, salesOrderRepository.count());
    assertEquals(customer.getId(), firstResponse.customerId());
    assertEquals(customer.getId(), secondResponse.customerId());
    assertNotEquals(firstResponse.orderNumber(), secondResponse.orderNumber());

    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(50, savedProduct.getQuantity());
    assertEquals(0L, stockMovementRepository.count());
  }
}
