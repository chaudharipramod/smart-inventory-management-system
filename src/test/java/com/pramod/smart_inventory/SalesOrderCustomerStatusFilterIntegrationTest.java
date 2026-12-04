package com.pramod.smart_inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.SalesOrder;
import com.pramod.smart_inventory.entity.SalesOrderStatus;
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
class SalesOrderCustomerStatusFilterIntegrationTest {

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
    product.setSku("CSF-" + UUID.randomUUID().toString().substring(0, 8));
    product.setName("Customer Status Filter Product");
    product.setDescription("Customer status filter integration test");
    product.setPrice(new BigDecimal("100.00"));
    product.setQuantity(50);
    product.setMinimumStockLevel(3);
    product.setActive(true);
    product = productRepository.save(product);
  }

  private Customer createCustomer(String name) {
    Customer customer = new Customer();
    customer.setName(name + " Customer");
    customer.setEmail(name.toLowerCase() + "-csf-" + UUID.randomUUID() + "@test.com");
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
  void shouldReturnOrdersMatchingCustomerAndStatus() {
    createOrder(firstCustomer, 2);
    createOrder(firstCustomer, 3);
    createOrder(secondCustomer, 4);

    List<SalesOrder> orders = salesOrderRepository.findAll();

    SalesOrder confirmedOrder =
        orders.stream()
            .filter(order -> order.getCustomer().getId().equals(firstCustomer.getId()))
            .findFirst()
            .orElseThrow();

    confirmedOrder.setStatus(SalesOrderStatus.CONFIRMED);
    salesOrderRepository.save(confirmedOrder);

    var result =
        salesOrderService.getOrdersByCustomerAndStatus(
            firstCustomer.getId(), SalesOrderStatus.DRAFT, PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals(1, result.getContent().size());

    assertTrue(
        result.getContent().stream()
            .allMatch(
                order ->
                    order.customerId().equals(firstCustomer.getId())
                        && order.status() == SalesOrderStatus.DRAFT));

    assertEquals(0L, stockMovementRepository.count());

    Product savedProduct = productRepository.findById(product.getId()).orElseThrow();

    assertEquals(50, savedProduct.getQuantity());
  }

  private void createOrder(Customer customer, int quantity) {
    SalesOrderRequest request =
        new SalesOrderRequest(
            customer.getId(),
            List.of(new SalesOrderItemRequest(product.getId(), quantity)),
            "Customer status filter integration test");

    salesOrderService.createSalesOrder(request);
  }
}
