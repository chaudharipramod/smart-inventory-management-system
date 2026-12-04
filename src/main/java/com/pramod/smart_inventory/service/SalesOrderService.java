package com.pramod.smart_inventory.service;

import com.pramod.smart_inventory.dto.SalesOrderItemRequest;
import com.pramod.smart_inventory.dto.SalesOrderItemResponse;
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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SalesOrderService {

  private final SalesOrderRepository salesOrderRepository;
  private final CustomerRepository customerRepository;
  private final ProductRepository productRepository;
  private final StockManagementService stockManagementService;

  public SalesOrderService(
      SalesOrderRepository salesOrderRepository,
      CustomerRepository customerRepository,
      ProductRepository productRepository,
      StockManagementService stockManagementService) {

    this.salesOrderRepository = salesOrderRepository;
    this.customerRepository = customerRepository;
    this.productRepository = productRepository;
    this.stockManagementService = stockManagementService;
  }

  // CREATE SALES ORDER
  @Transactional
  public SalesOrderResponse createSalesOrder(SalesOrderRequest request) {

    validateRequest(request);

    Customer customer =
        customerRepository
            .findById(request.customerId())
            .orElseThrow(
                () -> new EntityNotFoundException("Customer not found: " + request.customerId()));

    if (!customer.isActive()) {
      throw new IllegalArgumentException("Cannot create an order for an inactive customer.");
    }

    validateDuplicateProducts(request.items());

    SalesOrder order = new SalesOrder();

    order.setOrderNumber(generateOrderNumber());
    order.setCustomer(customer);
    order.setStatus(SalesOrderStatus.DRAFT);
    order.setNotes(normalizeNote(request.notes()));

    BigDecimal total = BigDecimal.ZERO;

    for (SalesOrderItemRequest itemRequest : request.items()) {

      Product product =
          productRepository
              .findById(itemRequest.productId())
              .orElseThrow(
                  () ->
                      new EntityNotFoundException("Product not found: " + itemRequest.productId()));

      if (!Boolean.TRUE.equals(product.getActive())) {
        throw new IllegalArgumentException("Product is inactive: " + product.getName());
      }

      if (product.getPrice() == null || product.getPrice().signum() < 0) {
        throw new IllegalStateException("Product has an invalid price: " + product.getName());
      }

      SalesOrderItem item = new SalesOrderItem();

      item.setProduct(product);
      item.setQuantity(itemRequest.quantity());
      item.setUnitPrice(product.getPrice());

      item.calculateLineTotal();

      total = total.add(item.getLineTotal());

      order.addItem(item);
    }

    order.setTotalAmount(total);

    SalesOrder savedOrder = salesOrderRepository.save(order);

    return mapToResponse(savedOrder);
  }

  // GET SALES ORDER BY ID
  public SalesOrderResponse getSalesOrderById(Long id) {

    validateId(id);

    SalesOrder order =
        salesOrderRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Sales order not found: " + id));

    return mapToResponse(order);
  }

  // GET ALL SALES ORDERS
  public Page<SalesOrderResponse> getAllSalesOrders(Pageable pageable) {

    validatePageable(pageable);

    return salesOrderRepository.findAll(pageable).map(this::mapToResponse);
  }

  // GET ORDERS BY CUSTOMER
  public Page<SalesOrderResponse> getOrdersByCustomer(Long customerId, Pageable pageable) {

    validateId(customerId);
    validatePageable(pageable);

    if (!customerRepository.existsById(customerId)) {
      throw new EntityNotFoundException("Customer not found: " + customerId);
    }

    return salesOrderRepository.findByCustomerId(customerId, pageable).map(this::mapToResponse);
  }

  // GET ORDERS BY CUSTOMER AND STATUS
  public Page<SalesOrderResponse> getOrdersByCustomerAndStatus(
      Long customerId, SalesOrderStatus status, Pageable pageable) {

    if (customerId == null || customerId <= 0) {
      throw new IllegalArgumentException("Customer ID must be positive");
    }

    if (status == null) {
      throw new IllegalArgumentException("Sales order status is required");
    }

    validatePageable(pageable);

    if (!customerRepository.existsById(customerId)) {
      throw new EntityNotFoundException("Customer not found: " + customerId);
    }

    return salesOrderRepository
        .findByCustomerIdAndStatus(customerId, status, pageable)
        .map(this::mapToResponse);
  }

  // GET ORDERS BY STATUS
  public Page<SalesOrderResponse> getOrdersByStatus(SalesOrderStatus status, Pageable pageable) {

    if (status == null) {
      throw new IllegalArgumentException("Order status is required.");
    }

    validatePageable(pageable);

    return salesOrderRepository.findByStatus(status, pageable).map(this::mapToResponse);
  }

  // CONFIRM SALES ORDER AND DEDUCT STOCK
  @Transactional
  public SalesOrderResponse confirmSalesOrder(Long id) {

    validateId(id);

    SalesOrder order =
        salesOrderRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Sales order not found: " + id));

    if (order.getStatus() != SalesOrderStatus.DRAFT) {
      throw new IllegalStateException("Only draft orders can be confirmed.");
    }

    if (order.getItems().isEmpty()) {
      throw new IllegalStateException("Cannot confirm an order without items.");
    }

    // Process products in a consistent order to reduce deadlocks.
    List<SalesOrderItem> sortedItems =
        order.getItems().stream()
            .sorted((a, b) -> Long.compare(a.getProduct().getId(), b.getProduct().getId()))
            .toList();

    for (SalesOrderItem item : sortedItems) {

      Product product = item.getProduct();

      if (!Boolean.TRUE.equals(product.getActive())) {
        throw new IllegalArgumentException("Product is inactive: " + product.getName());
      }

      stockManagementService.processStockMovement(
          new StockMovementRequest(
              product.getId(),
              MovementType.STOCK_OUT,
              item.getQuantity(),
              "Sales order " + order.getOrderNumber()));
    }

    order.setStatus(SalesOrderStatus.CONFIRMED);

    return mapToResponse(salesOrderRepository.save(order));
  }

  // CANCEL SALES ORDER AND RESTORE STOCK
  @Transactional
  public SalesOrderResponse cancelSalesOrder(Long id) {

    validateId(id);

    SalesOrder order =
        salesOrderRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Sales order not found: " + id));

    if (order.getStatus() == SalesOrderStatus.CANCELLED) {
      throw new IllegalStateException("Sales order is already cancelled.");
    }

    if (order.getStatus() == SalesOrderStatus.SHIPPED
        || order.getStatus() == SalesOrderStatus.DELIVERED) {

      throw new IllegalStateException("Shipped or delivered orders cannot be cancelled.");
    }

    if (order.getStatus() != SalesOrderStatus.DRAFT
        && order.getStatus() != SalesOrderStatus.CONFIRMED
        && order.getStatus() != SalesOrderStatus.PROCESSING) {

      throw new IllegalStateException("This order cannot be cancelled.");
    }

    boolean stockWasDeducted =
        order.getStatus() == SalesOrderStatus.CONFIRMED
            || order.getStatus() == SalesOrderStatus.PROCESSING;

    if (stockWasDeducted) {

      List<SalesOrderItem> sortedItems =
          order.getItems().stream()
              .sorted((a, b) -> Long.compare(a.getProduct().getId(), b.getProduct().getId()))
              .toList();

      for (SalesOrderItem item : sortedItems) {

        stockManagementService.processStockMovement(
            new StockMovementRequest(
                item.getProduct().getId(),
                MovementType.STOCK_IN,
                item.getQuantity(),
                "Cancellation of sales order " + order.getOrderNumber()));
      }
    }

    order.setStatus(SalesOrderStatus.CANCELLED);

    return mapToResponse(salesOrderRepository.save(order));
  }

  // VALIDATE REQUEST
  private void validateRequest(SalesOrderRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Sales order request cannot be null.");
    }

    if (request.customerId() == null || request.customerId() <= 0) {
      throw new IllegalArgumentException("Customer ID must be positive.");
    }

    if (request.items() == null || request.items().isEmpty()) {
      throw new IllegalArgumentException("An order must contain at least one item.");
    }

    if (request.items().size() > 100) {
      throw new IllegalArgumentException("An order cannot contain more than 100 items.");
    }
  }

  // VALIDATE DUPLICATE PRODUCTS
  private void validateDuplicateProducts(List<SalesOrderItemRequest> items) {

    Set<Long> productIds = new HashSet<>();

    for (SalesOrderItemRequest item : items) {

      if (item == null
          || item.productId() == null
          || item.quantity() == null
          || item.quantity() <= 0) {

        throw new IllegalArgumentException(
            "Every order item must have a valid product " + "and positive quantity.");
      }

      if (!productIds.add(item.productId())) {
        throw new IllegalArgumentException(
            "Duplicate products are not allowed in one order: " + item.productId());
      }
    }
  }

  // VALIDATE ID
  private void validateId(Long id) {

    if (id == null || id <= 0) {
      throw new IllegalArgumentException("ID must be positive.");
    }
  }

  // VALIDATE PAGINATION
  private void validatePageable(Pageable pageable) {

    if (pageable == null || pageable.isUnpaged()) {
      throw new IllegalArgumentException("A paginated request is required.");
    }

    if (pageable.getPageSize() > 100) {
      throw new IllegalArgumentException("Page size cannot exceed 100.");
    }
  }

  // GENERATE ORDER NUMBER
  private String generateOrderNumber() {

    return "SO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
  }

  // NORMALIZE NOTES
  private String normalizeNote(String note) {

    if (note == null || note.isBlank()) {
      return null;
    }

    return note.trim();
  }

  // MAP ENTITY TO RESPONSE
  private SalesOrderResponse mapToResponse(SalesOrder order) {

    Customer customer = order.getCustomer();

    List<SalesOrderItemResponse> itemResponses = new ArrayList<>();

    for (SalesOrderItem item : order.getItems()) {

      Product product = item.getProduct();

      itemResponses.add(
          new SalesOrderItemResponse(
              item.getId(),
              product.getId(),
              product.getName(),
              product.getSku(),
              item.getQuantity(),
              item.getUnitPrice(),
              item.getLineTotal()));
    }

    return new SalesOrderResponse(
        order.getId(),
        order.getOrderNumber(),
        customer.getId(),
        customer.getName(),
        customer.getEmail(),
        order.getStatus(),
        order.getTotalAmount(),
        order.getNotes(),
        List.copyOf(itemResponses),
        order.getCreatedAt(),
        order.getUpdatedAt());
  }
}
