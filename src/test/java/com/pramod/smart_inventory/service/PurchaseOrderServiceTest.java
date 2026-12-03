package com.pramod.smart_inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.pramod.smart_inventory.dto.PurchaseOrderItemRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderReceiveItemRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderReceiveRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderResponse;
import com.pramod.smart_inventory.dto.StockMovementRequest;
import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.entity.PurchaseOrder;
import com.pramod.smart_inventory.entity.PurchaseOrderItem;
import com.pramod.smart_inventory.entity.PurchaseOrderStatus;
import com.pramod.smart_inventory.entity.Supplier;
import com.pramod.smart_inventory.repository.ProductRepository;
import com.pramod.smart_inventory.repository.PurchaseOrderItemRepository;
import com.pramod.smart_inventory.repository.PurchaseOrderRepository;
import com.pramod.smart_inventory.repository.SupplierRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceTest {

  @Mock private PurchaseOrderRepository purchaseOrderRepository;

  @Mock private PurchaseOrderItemRepository purchaseOrderItemRepository;

  @Mock private SupplierRepository supplierRepository;

  @Mock private ProductRepository productRepository;

  @Mock private StockManagementService stockManagementService;

  @InjectMocks private PurchaseOrderService purchaseOrderService;

  private Supplier supplier;
  private Product product;
  private PurchaseOrder purchaseOrder;
  private PurchaseOrderItem purchaseOrderItem;

  @BeforeEach
  void setUp() {

    supplier = new Supplier();
    supplier.setId(1L);
    supplier.setName("ABC Suppliers");
    supplier.setActive(true);

    product = new Product();
    product.setId(1L);
    product.setName("Laptop");
    product.setSku("LAP-001");
    product.setQuantity(50);
    product.setMinimumStockLevel(5);
    product.setPrice(new BigDecimal("50000.00"));
    product.setActive(true);

    purchaseOrder = new PurchaseOrder();
    purchaseOrder.setId(1L);
    purchaseOrder.setOrderNumber("PO-20261203-TEST1234");
    purchaseOrder.setSupplier(supplier);
    purchaseOrder.setStatus(PurchaseOrderStatus.ORDERED);
    purchaseOrder.setOrderDate(LocalDate.now());
    purchaseOrder.setTotalAmount(new BigDecimal("5000.00"));

    purchaseOrderItem = new PurchaseOrderItem();
    purchaseOrderItem.setId(1L);
    purchaseOrderItem.setPurchaseOrder(purchaseOrder);
    purchaseOrderItem.setProduct(product);
    purchaseOrderItem.setQuantityOrdered(100);
    purchaseOrderItem.setQuantityReceived(0);
    purchaseOrderItem.setUnitCost(new BigDecimal("50.00"));
    purchaseOrderItem.setLineTotal(new BigDecimal("5000.00"));
  }

  // ---------------------------------------------------------
  // CREATE PURCHASE ORDER TESTS
  // ---------------------------------------------------------

  @Test
  void createPurchaseOrderShouldSaveOrderAndItems() {

    PurchaseOrderRequest request =
        new PurchaseOrderRequest(
            1L,
            LocalDate.now().plusDays(7),
            "December inventory",
            List.of(new PurchaseOrderItemRequest(1L, 100, new BigDecimal("50.00"))));

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    when(purchaseOrderRepository.save(any(PurchaseOrder.class)))
        .thenAnswer(
            invocation -> {
              PurchaseOrder order = invocation.getArgument(0);
              order.setId(1L);
              return order;
            });

    when(purchaseOrderItemRepository.save(any(PurchaseOrderItem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    when(purchaseOrderItemRepository.findByPurchaseOrderId(1L))
        .thenReturn(List.of(purchaseOrderItem));

    PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(request);

    assertNotNull(response);
    assertEquals(1L, response.supplierId());
    assertEquals("ABC Suppliers", response.supplierName());
    assertEquals(PurchaseOrderStatus.DRAFT, response.status());
    assertEquals(new BigDecimal("5000.00"), response.totalAmount());

    verify(purchaseOrderRepository, times(2)).save(any(PurchaseOrder.class));

    verify(purchaseOrderItemRepository).save(any(PurchaseOrderItem.class));
  }

  @Test
  void createPurchaseOrderShouldCalculateMultipleItemTotals() {

    Product secondProduct = new Product();
    secondProduct.setId(2L);
    secondProduct.setName("Mouse");
    secondProduct.setSku("MOU-001");
    secondProduct.setActive(true);

    PurchaseOrderRequest request =
        new PurchaseOrderRequest(
            1L,
            LocalDate.now().plusDays(5),
            "Multiple products",
            List.of(
                new PurchaseOrderItemRequest(1L, 2, new BigDecimal("100.00")),
                new PurchaseOrderItemRequest(2L, 3, new BigDecimal("50.00"))));

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    when(productRepository.findById(2L)).thenReturn(Optional.of(secondProduct));

    when(purchaseOrderRepository.save(any(PurchaseOrder.class)))
        .thenAnswer(
            invocation -> {
              PurchaseOrder order = invocation.getArgument(0);
              order.setId(1L);
              return order;
            });

    when(purchaseOrderItemRepository.save(any(PurchaseOrderItem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of());

    PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(request);

    assertEquals(new BigDecimal("350.00"), response.totalAmount());

    verify(purchaseOrderItemRepository, times(2)).save(any(PurchaseOrderItem.class));
  }

  @Test
  void createPurchaseOrderShouldRejectMissingSupplier() {

    PurchaseOrderRequest request =
        new PurchaseOrderRequest(
            99L,
            LocalDate.now().plusDays(5),
            null,
            List.of(new PurchaseOrderItemRequest(1L, 10, new BigDecimal("50.00"))));

    when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> purchaseOrderService.createPurchaseOrder(request));

    verify(purchaseOrderRepository, never()).save(any(PurchaseOrder.class));
  }

  @Test
  void createPurchaseOrderShouldRejectInactiveSupplier() {

    supplier.setActive(false);

    PurchaseOrderRequest request =
        new PurchaseOrderRequest(
            1L,
            LocalDate.now().plusDays(5),
            null,
            List.of(new PurchaseOrderItemRequest(1L, 10, new BigDecimal("50.00"))));

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    assertThrows(
        IllegalArgumentException.class, () -> purchaseOrderService.createPurchaseOrder(request));

    verify(purchaseOrderRepository, never()).save(any(PurchaseOrder.class));
  }

  @Test
  void createPurchaseOrderShouldRejectMissingProduct() {

    PurchaseOrderRequest request =
        new PurchaseOrderRequest(
            1L,
            LocalDate.now().plusDays(5),
            null,
            List.of(new PurchaseOrderItemRequest(99L, 10, new BigDecimal("50.00"))));

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    when(productRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> purchaseOrderService.createPurchaseOrder(request));

    verify(purchaseOrderItemRepository, never()).save(any(PurchaseOrderItem.class));
  }

  @Test
  void createPurchaseOrderShouldRejectDuplicateProducts() {

    PurchaseOrderRequest request =
        new PurchaseOrderRequest(
            1L,
            LocalDate.now().plusDays(5),
            null,
            List.of(
                new PurchaseOrderItemRequest(1L, 10, new BigDecimal("50.00")),
                new PurchaseOrderItemRequest(1L, 20, new BigDecimal("50.00"))));

    assertThrows(
        IllegalArgumentException.class, () -> purchaseOrderService.createPurchaseOrder(request));

    verifyNoInteractions(supplierRepository);
    verifyNoInteractions(productRepository);
  }

  // ---------------------------------------------------------
  // PURCHASE ORDER RETRIEVAL TESTS
  // ---------------------------------------------------------

  @Test
  void getPurchaseOrderByIdShouldReturnOrder() {

    when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(purchaseOrder));

    when(purchaseOrderItemRepository.findByPurchaseOrderId(1L))
        .thenReturn(List.of(purchaseOrderItem));

    PurchaseOrderResponse response = purchaseOrderService.getPurchaseOrderById(1L);

    assertEquals(1L, response.id());
    assertEquals("ABC Suppliers", response.supplierName());
    assertEquals(PurchaseOrderStatus.ORDERED, response.status());
    assertEquals(1, response.items().size());
  }

  @Test
  void getPurchaseOrderByIdShouldRejectMissingOrder() {

    when(purchaseOrderRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> purchaseOrderService.getPurchaseOrderById(99L));
  }

  // ---------------------------------------------------------
  // PURCHASE ORDER STATUS TESTS
  // ---------------------------------------------------------

  @Test
  void updatePurchaseOrderStatusShouldChangeDraftToOrdered() {

    purchaseOrder.setStatus(PurchaseOrderStatus.DRAFT);

    when(purchaseOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(purchaseOrder));

    when(purchaseOrderRepository.save(purchaseOrder)).thenReturn(purchaseOrder);

    when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of());

    PurchaseOrderResponse response =
        purchaseOrderService.updatePurchaseOrderStatus(1L, PurchaseOrderStatus.ORDERED);

    assertEquals(PurchaseOrderStatus.ORDERED, response.status());
  }

  @Test
  void updatePurchaseOrderStatusShouldRejectInvalidTransition() {

    when(purchaseOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(purchaseOrder));

    assertThrows(
        IllegalArgumentException.class,
        () -> purchaseOrderService.updatePurchaseOrderStatus(1L, PurchaseOrderStatus.DRAFT));

    verify(purchaseOrderRepository, never()).save(any(PurchaseOrder.class));
  }

  // ---------------------------------------------------------
  // PARTIAL RECEIVING TESTS
  // ---------------------------------------------------------

  @Test
  void receivePurchaseOrderItemsShouldUpdateStockAndQuantity() {

    when(purchaseOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(purchaseOrder));

    when(purchaseOrderItemRepository.findByIdForUpdate(1L))
        .thenReturn(Optional.of(purchaseOrderItem));

    when(purchaseOrderItemRepository.findByPurchaseOrderId(1L))
        .thenReturn(List.of(purchaseOrderItem));

    when(purchaseOrderItemRepository.save(purchaseOrderItem)).thenReturn(purchaseOrderItem);

    when(purchaseOrderRepository.save(purchaseOrder)).thenReturn(purchaseOrder);

    PurchaseOrderReceiveRequest request =
        new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveItemRequest(1L, 40)));

    PurchaseOrderResponse response = purchaseOrderService.receivePurchaseOrderItems(1L, request);

    assertEquals(40, purchaseOrderItem.getQuantityReceived());

    assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, response.status());

    verify(stockManagementService).processStockMovement(any(StockMovementRequest.class));

    verify(purchaseOrderItemRepository).save(purchaseOrderItem);
  }

  @Test
  void receivePurchaseOrderItemsShouldCompleteOrder() {

    when(purchaseOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(purchaseOrder));

    when(purchaseOrderItemRepository.findByIdForUpdate(1L))
        .thenReturn(Optional.of(purchaseOrderItem));

    when(purchaseOrderItemRepository.findByPurchaseOrderId(1L))
        .thenReturn(List.of(purchaseOrderItem));

    when(purchaseOrderItemRepository.save(purchaseOrderItem)).thenReturn(purchaseOrderItem);

    when(purchaseOrderRepository.save(purchaseOrder)).thenReturn(purchaseOrder);

    PurchaseOrderReceiveRequest request =
        new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveItemRequest(1L, 100)));

    PurchaseOrderResponse response = purchaseOrderService.receivePurchaseOrderItems(1L, request);

    assertEquals(100, purchaseOrderItem.getQuantityReceived());

    assertEquals(PurchaseOrderStatus.RECEIVED, response.status());

    verify(stockManagementService).processStockMovement(any(StockMovementRequest.class));
  }

  @Test
  void receivePurchaseOrderItemsShouldRejectExcessQuantity() {

    purchaseOrderItem.setQuantityReceived(80);

    when(purchaseOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(purchaseOrder));

    when(purchaseOrderItemRepository.findByIdForUpdate(1L))
        .thenReturn(Optional.of(purchaseOrderItem));

    PurchaseOrderReceiveRequest request =
        new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveItemRequest(1L, 30)));

    assertThrows(
        IllegalArgumentException.class,
        () -> purchaseOrderService.receivePurchaseOrderItems(1L, request));

    assertEquals(80, purchaseOrderItem.getQuantityReceived());

    verify(stockManagementService, never()).processStockMovement(any(StockMovementRequest.class));
  }

  @Test
  void receivePurchaseOrderItemsShouldRejectCancelledOrder() {

    purchaseOrder.setStatus(PurchaseOrderStatus.CANCELLED);

    when(purchaseOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(purchaseOrder));

    PurchaseOrderReceiveRequest request =
        new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveItemRequest(1L, 10)));

    assertThrows(
        IllegalStateException.class,
        () -> purchaseOrderService.receivePurchaseOrderItems(1L, request));

    verifyNoInteractions(stockManagementService);
  }

  @Test
  void receivePurchaseOrderItemsShouldRejectDuplicateItemIds() {

    // Duplicate IDs are rejected before any repository access.
    // Therefore, no repository stubbing is required here.

    PurchaseOrderReceiveRequest request =
        new PurchaseOrderReceiveRequest(
            List.of(
                new PurchaseOrderReceiveItemRequest(1L, 10),
                new PurchaseOrderReceiveItemRequest(1L, 20)));

    assertThrows(
        IllegalArgumentException.class,
        () -> purchaseOrderService.receivePurchaseOrderItems(1L, request));

    verifyNoInteractions(
        purchaseOrderRepository, purchaseOrderItemRepository, stockManagementService);
  }

  @Test
  void receivePurchaseOrderItemsShouldRejectItemFromAnotherOrder() {

    PurchaseOrder anotherOrder = new PurchaseOrder();
    anotherOrder.setId(2L);

    purchaseOrderItem.setPurchaseOrder(anotherOrder);

    when(purchaseOrderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(purchaseOrder));

    when(purchaseOrderItemRepository.findByIdForUpdate(1L))
        .thenReturn(Optional.of(purchaseOrderItem));

    PurchaseOrderReceiveRequest request =
        new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveItemRequest(1L, 10)));

    assertThrows(
        IllegalArgumentException.class,
        () -> purchaseOrderService.receivePurchaseOrderItems(1L, request));

    verifyNoInteractions(stockManagementService);
  }

  @Test
  void receivePurchaseOrderItemsShouldRejectNullRequest() {

    assertThrows(
        IllegalArgumentException.class,
        () -> purchaseOrderService.receivePurchaseOrderItems(1L, null));

    verifyNoInteractions(stockManagementService);
  }
}
