package com.pramod.smart_inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.dto.SalesOrderResponse;
import com.pramod.smart_inventory.dto.StockMovementRequest;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.entity.MovementType;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.SalesOrder;
import com.pramod.smart_inventory.entity.SalesOrderItem;
import com.pramod.smart_inventory.entity.SalesOrderStatus;
import com.pramod.smart_inventory.repository.CustomerRepository;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.SalesOrderRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class SalesOrderServiceTest {

  @Mock private SalesOrderRepository salesOrderRepository;

  @Mock private CustomerRepository customerRepository;

  @Mock private ProductRepository productRepository;

  @Mock private StockManagementService stockManagementService;

  @InjectMocks private SalesOrderService salesOrderService;

  private Customer customer;
  private Product product;

  @BeforeEach
  void setUp() {

    customer = new Customer();
    customer.setId(1L);
    customer.setName("Test Customer");
    customer.setEmail("customer@example.com");
    customer.setActive(true);

    product = new Product();
    product.setId(1L);
    product.setName("Laptop");
    product.setSku("LAP-001");
    product.setPrice(new BigDecimal("50000.00"));
    product.setQuantity(20);
    product.setActive(true);
  }

  // CREATE ORDER

  @Test
  void createSalesOrder_shouldCreateDraftOrder() {

    SalesOrderRequest request = createRequest(1L, 2);

    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    when(salesOrderRepository.save(any(SalesOrder.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SalesOrderResponse response = salesOrderService.createSalesOrder(request);

    assertNotNull(response);
    assertNotNull(response.orderNumber());
    assertTrue(response.orderNumber().startsWith("SO-"));
    assertEquals(SalesOrderStatus.DRAFT, response.status());
    assertEquals(new BigDecimal("100000.00"), response.totalAmount());
    assertEquals(1, response.items().size());

    verify(salesOrderRepository).save(any(SalesOrder.class));
    verifyNoInteractions(stockManagementService);
  }

  @Test
  void createSalesOrder_shouldRejectDuplicateProducts() {

    SalesOrderRequest request =
        new SalesOrderRequest(
            1L,
            List.of(new SalesOrderItemRequest(1L, 2), new SalesOrderItemRequest(1L, 3)),
            "Duplicate test");

    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    assertThrows(IllegalArgumentException.class, () -> salesOrderService.createSalesOrder(request));

    verifyNoInteractions(productRepository);
    verify(salesOrderRepository, never()).save(any());
  }

  @Test
  void createSalesOrder_shouldRejectInactiveCustomer() {

    customer.setActive(false);

    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    assertThrows(
        IllegalArgumentException.class,
        () -> salesOrderService.createSalesOrder(createRequest(1L, 2)));

    verifyNoInteractions(productRepository);
    verify(salesOrderRepository, never()).save(any());
  }

  @Test
  void createSalesOrder_shouldRejectInactiveProduct() {

    product.setActive(false);

    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    assertThrows(
        IllegalArgumentException.class,
        () -> salesOrderService.createSalesOrder(createRequest(1L, 2)));

    verify(salesOrderRepository, never()).save(any());
  }

  @Test
  void createSalesOrder_shouldThrowWhenCustomerNotFound() {

    when(customerRepository.findById(1L)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> salesOrderService.createSalesOrder(createRequest(1L, 2)));

    verifyNoInteractions(productRepository);
  }

  @Test
  void createSalesOrder_shouldThrowWhenProductNotFound() {

    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    when(productRepository.findById(1L)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> salesOrderService.createSalesOrder(createRequest(1L, 2)));

    verify(salesOrderRepository, never()).save(any());
  }

  @Test
  void createSalesOrder_shouldRejectNullRequest() {

    assertThrows(IllegalArgumentException.class, () -> salesOrderService.createSalesOrder(null));

    verifyNoInteractions(customerRepository);
    verifyNoInteractions(productRepository);
  }

  // CONFIRM ORDER

  @Test
  void confirmSalesOrder_shouldDeductStock() {

    SalesOrder order = createDraftOrder();

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

    when(salesOrderRepository.save(any(SalesOrder.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SalesOrderResponse response = salesOrderService.confirmSalesOrder(1L);

    assertEquals(SalesOrderStatus.CONFIRMED, response.status());

    ArgumentCaptor<StockMovementRequest> captor =
        ArgumentCaptor.forClass(StockMovementRequest.class);

    verify(stockManagementService).processStockMovement(captor.capture());

    StockMovementRequest movement = captor.getValue();

    assertEquals(1L, movement.productId());
    assertEquals(MovementType.STOCK_OUT, movement.movementType());
    assertEquals(2, movement.quantity());

    verify(salesOrderRepository).save(order);
  }

  @Test
  void confirmSalesOrder_shouldRejectAlreadyConfirmedOrder() {

    SalesOrder order = createDraftOrder();
    order.setStatus(SalesOrderStatus.CONFIRMED);

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

    assertThrows(IllegalStateException.class, () -> salesOrderService.confirmSalesOrder(1L));

    verifyNoInteractions(stockManagementService);
  }

  @Test
  void confirmSalesOrder_shouldThrowWhenOrderNotFound() {

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> salesOrderService.confirmSalesOrder(1L));

    verifyNoInteractions(stockManagementService);
  }

  @Test
  void confirmSalesOrder_shouldRejectInvalidId() {

    assertThrows(IllegalArgumentException.class, () -> salesOrderService.confirmSalesOrder(0L));

    verifyNoInteractions(salesOrderRepository);
  }

  @Test
  void confirmSalesOrder_shouldPropagateStockFailure() {

    SalesOrder order = createDraftOrder();

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

    when(stockManagementService.processStockMovement(any(StockMovementRequest.class)))
        .thenThrow(new IllegalArgumentException("Insufficient stock"));

    assertThrows(IllegalArgumentException.class, () -> salesOrderService.confirmSalesOrder(1L));

    assertEquals(SalesOrderStatus.DRAFT, order.getStatus());

    verify(salesOrderRepository, never()).save(any());
  }

  // CANCEL ORDER

  @Test
  void cancelSalesOrder_shouldRestoreStockForConfirmedOrder() {

    SalesOrder order = createDraftOrder();
    order.setStatus(SalesOrderStatus.CONFIRMED);

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

    when(salesOrderRepository.save(any(SalesOrder.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SalesOrderResponse response = salesOrderService.cancelSalesOrder(1L);

    assertEquals(SalesOrderStatus.CANCELLED, response.status());

    ArgumentCaptor<StockMovementRequest> captor =
        ArgumentCaptor.forClass(StockMovementRequest.class);

    verify(stockManagementService).processStockMovement(captor.capture());

    StockMovementRequest movement = captor.getValue();

    assertEquals(MovementType.STOCK_IN, movement.movementType());
    assertEquals(2, movement.quantity());

    verify(salesOrderRepository).save(order);
  }

  @Test
  void cancelSalesOrder_shouldNotRestoreStockForDraftOrder() {

    SalesOrder order = createDraftOrder();

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

    when(salesOrderRepository.save(any(SalesOrder.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SalesOrderResponse response = salesOrderService.cancelSalesOrder(1L);

    assertEquals(SalesOrderStatus.CANCELLED, response.status());

    verifyNoInteractions(stockManagementService);
  }

  @Test
  void cancelSalesOrder_shouldRejectAlreadyCancelledOrder() {

    SalesOrder order = createDraftOrder();
    order.setStatus(SalesOrderStatus.CANCELLED);

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

    assertThrows(IllegalStateException.class, () -> salesOrderService.cancelSalesOrder(1L));

    verifyNoInteractions(stockManagementService);
  }

  @Test
  void cancelSalesOrder_shouldRejectShippedOrder() {

    SalesOrder order = createDraftOrder();
    order.setStatus(SalesOrderStatus.SHIPPED);

    when(salesOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

    assertThrows(IllegalStateException.class, () -> salesOrderService.cancelSalesOrder(1L));

    verifyNoInteractions(stockManagementService);
  }

  // GET ORDERS

  @Test
  void getSalesOrderById_shouldReturnOrder() {

    SalesOrder order = createDraftOrder();

    when(salesOrderRepository.findById(1L)).thenReturn(Optional.of(order));

    SalesOrderResponse response = salesOrderService.getSalesOrderById(1L);

    assertNotNull(response);
    assertEquals(1L, response.id());
    assertEquals(SalesOrderStatus.DRAFT, response.status());
  }

  @Test
  void getSalesOrderById_shouldThrowWhenNotFound() {

    when(salesOrderRepository.findById(1L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> salesOrderService.getSalesOrderById(1L));
  }

  @Test
  void getAllSalesOrders_shouldReturnPagedOrders() {

    SalesOrder order = createDraftOrder();

    Page<SalesOrder> page = new PageImpl<>(List.of(order));

    when(salesOrderRepository.findAll(any(PageRequest.class))).thenReturn(page);

    Page<SalesOrderResponse> result = salesOrderService.getAllSalesOrders(PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals(1L, result.getContent().get(0).id());
  }

  // HELPERS

  private SalesOrderRequest createRequest(Long customerId, int quantity) {

    return new SalesOrderRequest(
        customerId, List.of(new SalesOrderItemRequest(1L, quantity)), "Test order");
  }

  private SalesOrder createDraftOrder() {

    SalesOrder order = new SalesOrder();

    order.setId(1L);
    order.setOrderNumber("SO-TEST000000001");
    order.setCustomer(customer);
    order.setStatus(SalesOrderStatus.DRAFT);
    order.setTotalAmount(new BigDecimal("100000.00"));

    SalesOrderItem item = new SalesOrderItem();

    item.setProduct(product);
    item.setQuantity(2);
    item.setUnitPrice(new BigDecimal("50000.00"));
    item.calculateLineTotal();

    order.addItem(item);

    return order;
  }
}
