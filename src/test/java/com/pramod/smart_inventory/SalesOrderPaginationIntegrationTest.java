package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
import org.springframework.data.domain.PageRequest;

@SpringBootTest
class SalesOrderPaginationIntegrationTest {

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
    customer.setName("Pagination Test Customer");
    customer.setEmail("pagination-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    customer = customerRepository.save(customer);

    product = new Product();
    product.setSku("PGN-" + UUID.randomUUID().toString().substring(0, 8));
    product.setName("Pagination Test Product");
    product.setDescription("Pagination integration test");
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
  void shouldReturnSalesOrdersInPages() {

    createOrder(1);
    createOrder(2);
    createOrder(3);

    var firstPage = salesOrderService.getAllSalesOrders(PageRequest.of(0, 2));

    assertNotNull(firstPage);
    assertEquals(3, firstPage.getTotalElements());
    assertEquals(2, firstPage.getTotalPages());
    assertEquals(2, firstPage.getContent().size());
    assertEquals(0, firstPage.getNumber());
    assertEquals(2, firstPage.getSize());

    var secondPage = salesOrderService.getAllSalesOrders(PageRequest.of(1, 2));

    assertNotNull(secondPage);
    assertEquals(3, secondPage.getTotalElements());
    assertEquals(2, secondPage.getTotalPages());
    assertEquals(1, secondPage.getContent().size());
    assertEquals(1, secondPage.getNumber());
    assertEquals(2, secondPage.getSize());

    assertEquals(0L, stockMovementRepository.count());

    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(50, savedProduct.getQuantity());
  }

  private void createOrder(int quantity) {
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), quantity)),
            "Pagination integration test");

    salesOrderService.createSalesOrder(request);
  }
}
