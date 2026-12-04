package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
class SalesOrderCustomerFilterIntegrationTest {

  @Autowired private SalesOrderService salesOrderService;

  @Autowired private CustomerRepository customerRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private SalesOrderRepository salesOrderRepository;

  @Autowired private StockMovementRepository stockMovementRepository;

  private Customer firstCustomer;
  private Customer secondCustomer;
  private Product product;

  @BeforeEach
  void setUp() {
    firstCustomer = createCustomer("First");
    secondCustomer = createCustomer("Second");

    product = new Product();
    product.setSku("SCF-" + UUID.randomUUID().toString().substring(0, 8));
    product.setName("Customer Filter Test Product");
    product.setDescription("Customer filter integration test");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(50);
    product.setMinimumStockLevel(3);
    product.setActive(true);
    product = productRepository.save(product);
  }

  private Customer createCustomer(String name) {
    Customer customer = new Customer();
    customer.setName(name + " Customer");
    customer.setEmail(name.toLowerCase() + "-filter-" + UUID.randomUUID() + "@test.com");
    customer.setActive(true);
    return customerRepository.save(customer);
  }

  @AfterEach
  void tearDown() {
    salesOrderRepository.deleteAll();
    stockMovementRepository.deleteAll();
    productRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  void shouldReturnOnlyOrdersForRequestedCustomer() {
    createOrder(firstCustomer, 2);
    createOrder(firstCustomer, 3);
    createOrder(secondCustomer, 4);

    var result =
        salesOrderService.getOrdersByCustomer(firstCustomer.getId(), PageRequest.of(0, 10));

    assertEquals(2, result.getTotalElements());
    assertEquals(2, result.getContent().size());

    assertTrue(
        result.getContent().stream()
            .allMatch(order -> order.customerId().equals(firstCustomer.getId())));

    assertEquals(0L, stockMovementRepository.count());

    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(50, savedProduct.getQuantity());
  }

  private void createOrder(Customer customer, int quantity) {
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), quantity)),
            "Customer filter integration test");

    salesOrderService.createSalesOrder(request);
  }
}
