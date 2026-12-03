package com.pramod.smart_inventory.service;

import com.pramod.smart_inventory.dto.PurchaseOrderItemRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderItemResponse;
import com.pramod.smart_inventory.dto.PurchaseOrderReceiveItemRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderReceiveRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderResponse;
import com.pramod.smart_inventory.dto.StockMovementRequest;
import com.pramod.smart_inventory.entity.MovementType;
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
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PurchaseOrderService {

  private static final int MAX_ITEMS_PER_ORDER = 100;
  private static final int MAX_NOTES_LENGTH = 1000;
  private static final int MAX_UNIT_COST_SCALE = 2;

  private final PurchaseOrderRepository purchaseOrderRepository;
  private final PurchaseOrderItemRepository purchaseOrderItemRepository;
  private final SupplierRepository supplierRepository;
  private final ProductRepository productRepository;
  private final StockManagementService stockManagementService;

  public PurchaseOrderService(
      PurchaseOrderRepository purchaseOrderRepository,
      PurchaseOrderItemRepository purchaseOrderItemRepository,
      SupplierRepository supplierRepository,
      ProductRepository productRepository,
      StockManagementService stockManagementService) {

    this.purchaseOrderRepository = purchaseOrderRepository;
    this.purchaseOrderItemRepository = purchaseOrderItemRepository;
    this.supplierRepository = supplierRepository;
    this.productRepository = productRepository;
    this.stockManagementService = stockManagementService;
  }

  // ---------------------------------------------------------
  // CREATE PURCHASE ORDER
  // ---------------------------------------------------------

  public PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request) {

    validatePurchaseOrderRequest(request);
    validateExpectedDeliveryDate(request.expectedDeliveryDate());

    Supplier supplier =
        supplierRepository
            .findById(request.supplierId())
            .orElseThrow(
                () -> new EntityNotFoundException("Supplier not found: " + request.supplierId()));

    if (!Boolean.TRUE.equals(supplier.getActive())) {
      throw new IllegalArgumentException(
          "Cannot create a purchase order for an inactive supplier.");
    }

    PurchaseOrder purchaseOrder = new PurchaseOrder();

    purchaseOrder.setOrderNumber(generateOrderNumber());
    purchaseOrder.setSupplier(supplier);
    purchaseOrder.setStatus(PurchaseOrderStatus.DRAFT);
    purchaseOrder.setOrderDate(LocalDate.now());
    purchaseOrder.setExpectedDeliveryDate(request.expectedDeliveryDate());
    purchaseOrder.setNotes(normalizeText(request.notes()));
    purchaseOrder.setTotalAmount(BigDecimal.ZERO);

    PurchaseOrder savedOrder = purchaseOrderRepository.save(purchaseOrder);

    BigDecimal totalAmount = BigDecimal.ZERO;

    for (PurchaseOrderItemRequest itemRequest : request.items()) {

      Product product =
          productRepository
              .findById(itemRequest.productId())
              .orElseThrow(
                  () ->
                      new EntityNotFoundException("Product not found: " + itemRequest.productId()));

      if (!Boolean.TRUE.equals(product.getActive())) {
        throw new IllegalArgumentException(
            "Cannot order an inactive product: " + product.getName());
      }

      BigDecimal lineTotal =
          itemRequest.unitCost().multiply(BigDecimal.valueOf(itemRequest.quantityOrdered()));

      PurchaseOrderItem item = new PurchaseOrderItem();

      item.setPurchaseOrder(savedOrder);
      item.setProduct(product);
      item.setQuantityOrdered(itemRequest.quantityOrdered());
      item.setQuantityReceived(0);
      item.setUnitCost(itemRequest.unitCost());
      item.setLineTotal(lineTotal);

      purchaseOrderItemRepository.save(item);

      totalAmount = totalAmount.add(lineTotal);
    }

    savedOrder.setTotalAmount(totalAmount);

    PurchaseOrder finalOrder = purchaseOrderRepository.save(savedOrder);

    return mapToResponse(finalOrder);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDER BY ID
  // ---------------------------------------------------------

  @Transactional(readOnly = true)
  public PurchaseOrderResponse getPurchaseOrderById(Long orderId) {

    PurchaseOrder purchaseOrder = findPurchaseOrder(orderId);

    return mapToResponse(purchaseOrder);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDER BY ORDER NUMBER
  // ---------------------------------------------------------

  @Transactional(readOnly = true)
  public PurchaseOrderResponse getPurchaseOrderByOrderNumber(String orderNumber) {

    if (orderNumber == null || orderNumber.isBlank()) {
      throw new IllegalArgumentException("Order number is required.");
    }

    String normalizedOrderNumber = orderNumber.trim();

    PurchaseOrder purchaseOrder =
        purchaseOrderRepository
            .findByOrderNumber(normalizedOrderNumber)
            .orElseThrow(
                () ->
                    new EntityNotFoundException(
                        "Purchase order not found: " + normalizedOrderNumber));

    return mapToResponse(purchaseOrder);
  }

  // ---------------------------------------------------------
  // GET ALL PURCHASE ORDERS
  // ---------------------------------------------------------

  @Transactional(readOnly = true)
  public Page<PurchaseOrderResponse> getAllPurchaseOrders(Pageable pageable) {

    validatePageable(pageable);

    return purchaseOrderRepository.findAll(pageable).map(this::mapToResponse);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY STATUS
  // ---------------------------------------------------------

  @Transactional(readOnly = true)
  public Page<PurchaseOrderResponse> getPurchaseOrdersByStatus(
      PurchaseOrderStatus status, Pageable pageable) {

    if (status == null) {
      throw new IllegalArgumentException("Purchase order status is required.");
    }

    validatePageable(pageable);

    return purchaseOrderRepository.findByStatus(status, pageable).map(this::mapToResponse);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY SUPPLIER
  // ---------------------------------------------------------

  @Transactional(readOnly = true)
  public Page<PurchaseOrderResponse> getPurchaseOrdersBySupplier(
      Long supplierId, Pageable pageable) {

    validatePositiveId(supplierId, "Supplier ID");
    validatePageable(pageable);

    if (!supplierRepository.existsById(supplierId)) {
      throw new EntityNotFoundException("Supplier not found: " + supplierId);
    }

    return purchaseOrderRepository.findBySupplierId(supplierId, pageable).map(this::mapToResponse);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY SUPPLIER AND STATUS
  // ---------------------------------------------------------

  @Transactional(readOnly = true)
  public Page<PurchaseOrderResponse> getPurchaseOrdersBySupplierAndStatus(
      Long supplierId, PurchaseOrderStatus status, Pageable pageable) {

    validatePositiveId(supplierId, "Supplier ID");

    if (status == null) {
      throw new IllegalArgumentException("Purchase order status is required.");
    }

    validatePageable(pageable);

    if (!supplierRepository.existsById(supplierId)) {
      throw new EntityNotFoundException("Supplier not found: " + supplierId);
    }

    return purchaseOrderRepository
        .findBySupplierIdAndStatus(supplierId, status, pageable)
        .map(this::mapToResponse);
  }

  // ---------------------------------------------------------
  // UPDATE PURCHASE ORDER STATUS
  // ---------------------------------------------------------

  public PurchaseOrderResponse updatePurchaseOrderStatus(
      Long orderId, PurchaseOrderStatus newStatus) {

    validatePositiveId(orderId, "Purchase order ID");

    if (newStatus == null) {
      throw new IllegalArgumentException("New purchase order status is required.");
    }

    PurchaseOrder purchaseOrder =
        purchaseOrderRepository
            .findByIdForUpdate(orderId)
            .orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + orderId));

    PurchaseOrderStatus currentStatus = purchaseOrder.getStatus();

    if (currentStatus == newStatus) {
      throw new IllegalArgumentException("Purchase order already has this status.");
    }

    if (newStatus == PurchaseOrderStatus.PARTIALLY_RECEIVED
        || newStatus == PurchaseOrderStatus.RECEIVED) {

      throw new IllegalArgumentException("Receiving statuses are managed automatically.");
    }

    boolean validTransition =
        (currentStatus == PurchaseOrderStatus.DRAFT
                && (newStatus == PurchaseOrderStatus.ORDERED
                    || newStatus == PurchaseOrderStatus.CANCELLED))
            || (currentStatus == PurchaseOrderStatus.ORDERED
                && newStatus == PurchaseOrderStatus.CANCELLED);

    if (!validTransition) {
      throw new IllegalArgumentException(
          "Invalid purchase order status transition: " + currentStatus + " to " + newStatus);
    }

    purchaseOrder.setStatus(newStatus);

    PurchaseOrder savedOrder = purchaseOrderRepository.save(purchaseOrder);

    return mapToResponse(savedOrder);
  }

  // ---------------------------------------------------------
  // RECEIVE PURCHASE ORDER ITEMS
  // ---------------------------------------------------------

  public PurchaseOrderResponse receivePurchaseOrderItems(
      Long orderId, PurchaseOrderReceiveRequest request) {

    validatePositiveId(orderId, "Purchase order ID");

    // Validate the complete request before database access.
    validateReceivingRequest(request);

    // Sort only after validating all entries.
    // Consistent lock order reduces deadlock risk.
    List<PurchaseOrderReceiveItemRequest> receivingItems =
        request.items().stream()
            .sorted(Comparator.comparing(PurchaseOrderReceiveItemRequest::itemId))
            .toList();

    // Lock the purchase order.
    PurchaseOrder purchaseOrder =
        purchaseOrderRepository
            .findByIdForUpdate(orderId)
            .orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + orderId));

    if (purchaseOrder.getStatus() != PurchaseOrderStatus.ORDERED
        && purchaseOrder.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {

      throw new IllegalStateException(
          "Only ordered or partially received purchase orders " + "can receive products.");
    }

    // Process each receiving item.
    for (PurchaseOrderReceiveItemRequest receivingItem : receivingItems) {

      Long itemId = receivingItem.itemId();

      // Lock purchase order item.
      PurchaseOrderItem item =
          purchaseOrderItemRepository
              .findByIdForUpdate(itemId)
              .orElseThrow(
                  () -> new EntityNotFoundException("Purchase order item not found: " + itemId));

      // Verify that the item belongs to this purchase order.
      if (item.getPurchaseOrder() == null || !orderId.equals(item.getPurchaseOrder().getId())) {

        throw new IllegalArgumentException(
            "Purchase order item does not belong to order: " + orderId);
      }

      int previousReceived = item.getQuantityReceived();
      int requestedQuantity = receivingItem.quantityReceived();
      int newReceived;

      try {
        newReceived = Math.addExact(previousReceived, requestedQuantity);
      } catch (ArithmeticException exception) {
        throw new IllegalArgumentException("Received quantity exceeds the supported limit.");
      }

      if (newReceived > item.getQuantityOrdered()) {
        throw new IllegalArgumentException(
            "Cannot receive more than ordered quantity. "
                + "Remaining quantity: "
                + (item.getQuantityOrdered() - previousReceived));
      }

      // Update product stock and create a stock movement.
      // StockManagementService joins this transaction.
      stockManagementService.processStockMovement(
          new StockMovementRequest(
              item.getProduct().getId(),
              MovementType.STOCK_IN,
              requestedQuantity,
              "Purchase order " + purchaseOrder.getOrderNumber() + " received"));

      item.setQuantityReceived(newReceived);

      purchaseOrderItemRepository.save(item);
    }

    // Recalculate order status using all its items.
    List<PurchaseOrderItem> allItems = purchaseOrderItemRepository.findByPurchaseOrderId(orderId);

    if (allItems.isEmpty()) {
      throw new IllegalStateException("Purchase order contains no items.");
    }

    boolean allReceived =
        allItems.stream()
            .allMatch(item -> item.getQuantityReceived().equals(item.getQuantityOrdered()));

    boolean partiallyReceived = allItems.stream().anyMatch(item -> item.getQuantityReceived() > 0);

    if (allReceived) {
      purchaseOrder.setStatus(PurchaseOrderStatus.RECEIVED);
    } else if (partiallyReceived) {
      purchaseOrder.setStatus(PurchaseOrderStatus.PARTIALLY_RECEIVED);
    }

    PurchaseOrder savedOrder = purchaseOrderRepository.save(purchaseOrder);

    return mapToResponse(savedOrder);
  }

  // ---------------------------------------------------------
  // VALIDATE RECEIVING REQUEST
  // ---------------------------------------------------------

  private void validateReceivingRequest(PurchaseOrderReceiveRequest request) {

    if (request == null || request.items() == null || request.items().isEmpty()) {

      throw new IllegalArgumentException("At least one purchase order item is required.");
    }

    if (request.items().size() > MAX_ITEMS_PER_ORDER) {
      throw new IllegalArgumentException("A maximum of 100 items can be received at once.");
    }

    Set<Long> itemIds = new HashSet<>();

    for (PurchaseOrderReceiveItemRequest item : request.items()) {

      if (item == null || item.itemId() == null || item.itemId() <= 0) {

        throw new IllegalArgumentException("Purchase order item ID must be valid.");
      }

      if (item.quantityReceived() == null || item.quantityReceived() <= 0) {

        throw new IllegalArgumentException("Received quantity must be greater than zero.");
      }

      if (!itemIds.add(item.itemId())) {
        throw new IllegalArgumentException("Duplicate purchase order item ID: " + item.itemId());
      }
    }
  }

  // ---------------------------------------------------------
  // FIND PURCHASE ORDER
  // ---------------------------------------------------------

  private PurchaseOrder findPurchaseOrder(Long orderId) {

    validatePositiveId(orderId, "Purchase order ID");

    return purchaseOrderRepository
        .findById(orderId)
        .orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + orderId));
  }

  // ---------------------------------------------------------
  // GENERATE UNIQUE ORDER NUMBER
  // ---------------------------------------------------------

  private String generateOrderNumber() {

    String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);

    String orderNumber;

    do {
      String uniquePart =
          UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

      orderNumber = "PO-" + date + "-" + uniquePart;

    } while (purchaseOrderRepository.existsByOrderNumber(orderNumber));

    return orderNumber;
  }

  // ---------------------------------------------------------
  // VALIDATE PURCHASE ORDER REQUEST
  // ---------------------------------------------------------

  private void validatePurchaseOrderRequest(PurchaseOrderRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Purchase order request cannot be null.");
    }

    validatePositiveId(request.supplierId(), "Supplier ID");

    if (request.items() == null || request.items().isEmpty()) {
      throw new IllegalArgumentException("Purchase order must contain at least one item.");
    }

    if (request.items().size() > MAX_ITEMS_PER_ORDER) {
      throw new IllegalArgumentException("Purchase order cannot contain more than 100 items.");
    }

    if (request.notes() != null && request.notes().length() > MAX_NOTES_LENGTH) {

      throw new IllegalArgumentException("Purchase order notes cannot exceed 1000 characters.");
    }

    Set<Long> productIds = new HashSet<>();

    for (PurchaseOrderItemRequest item : request.items()) {

      validateItemRequest(item);

      if (!productIds.add(item.productId())) {
        throw new IllegalArgumentException(
            "Duplicate product ID in purchase order: " + item.productId());
      }
    }
  }

  // ---------------------------------------------------------
  // VALIDATE PURCHASE ORDER ITEM
  // ---------------------------------------------------------

  private void validateItemRequest(PurchaseOrderItemRequest item) {

    if (item == null) {
      throw new IllegalArgumentException("Purchase order item cannot be null.");
    }

    validatePositiveId(item.productId(), "Product ID");

    if (item.quantityOrdered() == null || item.quantityOrdered() <= 0) {

      throw new IllegalArgumentException("Ordered quantity must be greater than zero.");
    }

    if (item.unitCost() == null || item.unitCost().compareTo(BigDecimal.ZERO) <= 0) {

      throw new IllegalArgumentException("Unit cost must be greater than zero.");
    }

    if (item.unitCost().scale() > MAX_UNIT_COST_SCALE) {
      throw new IllegalArgumentException("Unit cost cannot have more than two decimal places.");
    }
  }

  // ---------------------------------------------------------
  // VALIDATE EXPECTED DELIVERY DATE
  // ---------------------------------------------------------

  private void validateExpectedDeliveryDate(LocalDate date) {

    if (date != null && date.isBefore(LocalDate.now())) {
      throw new IllegalArgumentException("Expected delivery date cannot be in the past.");
    }
  }

  // ---------------------------------------------------------
  // VALIDATE POSITIVE ID
  // ---------------------------------------------------------

  private void validatePositiveId(Long id, String fieldName) {

    if (id == null || id <= 0) {
      throw new IllegalArgumentException(fieldName + " must be positive.");
    }
  }

  // ---------------------------------------------------------
  // VALIDATE PAGINATION
  // ---------------------------------------------------------

  private void validatePageable(Pageable pageable) {

    if (pageable == null) {
      throw new IllegalArgumentException("Pagination information is required.");
    }

    if (pageable.getPageSize() <= 0 || pageable.getPageSize() > 100) {

      throw new IllegalArgumentException("Page size must be between 1 and 100.");
    }
  }

  // ---------------------------------------------------------
  // NORMALIZE TEXT
  // ---------------------------------------------------------

  private String normalizeText(String text) {

    if (text == null || text.isBlank()) {
      return null;
    }

    return text.trim();
  }

  // ---------------------------------------------------------
  // MAP ENTITY TO RESPONSE DTO
  // ---------------------------------------------------------

  private PurchaseOrderResponse mapToResponse(PurchaseOrder purchaseOrder) {

    List<PurchaseOrderItemResponse> items =
        purchaseOrderItemRepository.findByPurchaseOrderId(purchaseOrder.getId()).stream()
            .map(this::mapItemToResponse)
            .toList();

    Supplier supplier = purchaseOrder.getSupplier();

    return new PurchaseOrderResponse(
        purchaseOrder.getId(),
        purchaseOrder.getOrderNumber(),
        supplier.getId(),
        supplier.getName(),
        purchaseOrder.getStatus(),
        purchaseOrder.getOrderDate(),
        purchaseOrder.getExpectedDeliveryDate(),
        purchaseOrder.getTotalAmount(),
        purchaseOrder.getNotes(),
        items,
        purchaseOrder.getCreatedAt(),
        purchaseOrder.getUpdatedAt());
  }

  // ---------------------------------------------------------
  // MAP PURCHASE ORDER ITEM TO RESPONSE DTO
  // ---------------------------------------------------------

  private PurchaseOrderItemResponse mapItemToResponse(PurchaseOrderItem item) {

    Product product = item.getProduct();

    return new PurchaseOrderItemResponse(
        item.getId(),
        product.getId(),
        product.getName(),
        product.getSku(),
        item.getQuantityOrdered(),
        item.getQuantityReceived(),
        item.getRemainingQuantity(),
        item.getUnitCost(),
        item.getLineTotal());
  }
}
