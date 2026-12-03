package com.pramod.smart_inventory.controller;

import com.pramod.smart_inventory.dto.PurchaseOrderReceiveRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderResponse;
import com.pramod.smart_inventory.entity.PurchaseOrderStatus;
import com.pramod.smart_inventory.service.PurchaseOrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/purchase-orders")
public class PurchaseOrderController {

  private final PurchaseOrderService purchaseOrderService;

  public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {

    this.purchaseOrderService = purchaseOrderService;
  }

  // ---------------------------------------------------------
  // CREATE PURCHASE ORDER
  // ---------------------------------------------------------

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public PurchaseOrderResponse createPurchaseOrder(
      @Valid @RequestBody PurchaseOrderRequest request) {

    return purchaseOrderService.createPurchaseOrder(request);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDER BY ID
  // ---------------------------------------------------------

  @GetMapping("/{id}")
  public PurchaseOrderResponse getPurchaseOrder(@PathVariable Long id) {

    return purchaseOrderService.getPurchaseOrderById(id);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDER BY ORDER NUMBER
  // ---------------------------------------------------------

  @GetMapping("/number/{orderNumber}")
  public PurchaseOrderResponse getPurchaseOrderByOrderNumber(@PathVariable String orderNumber) {

    return purchaseOrderService.getPurchaseOrderByOrderNumber(orderNumber);
  }

  // ---------------------------------------------------------
  // GET ALL PURCHASE ORDERS WITH PAGINATION
  // ---------------------------------------------------------

  @GetMapping
  public Page<PurchaseOrderResponse> getAllPurchaseOrders(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {

    validatePagination(page, size);

    Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

    return purchaseOrderService.getAllPurchaseOrders(pageable);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY STATUS
  // ---------------------------------------------------------

  @GetMapping("/status/{status}")
  public Page<PurchaseOrderResponse> getPurchaseOrdersByStatus(
      @PathVariable PurchaseOrderStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {

    validatePagination(page, size);

    Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

    return purchaseOrderService.getPurchaseOrdersByStatus(status, pageable);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY SUPPLIER
  // ---------------------------------------------------------

  @GetMapping("/supplier/{supplierId}")
  public Page<PurchaseOrderResponse> getPurchaseOrdersBySupplier(
      @PathVariable Long supplierId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {

    validatePagination(page, size);

    Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

    return purchaseOrderService.getPurchaseOrdersBySupplier(supplierId, pageable);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY SUPPLIER AND STATUS
  // ---------------------------------------------------------

  @GetMapping("/supplier/{supplierId}/status/{status}")
  public Page<PurchaseOrderResponse> getPurchaseOrdersBySupplierAndStatus(
      @PathVariable Long supplierId,
      @PathVariable PurchaseOrderStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {

    validatePagination(page, size);

    Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

    return purchaseOrderService.getPurchaseOrdersBySupplierAndStatus(supplierId, status, pageable);
  }

  // ---------------------------------------------------------
  // UPDATE PURCHASE ORDER STATUS
  // ---------------------------------------------------------

  @PatchMapping("/{id}/status")
  public PurchaseOrderResponse updatePurchaseOrderStatus(
      @PathVariable Long id, @RequestParam PurchaseOrderStatus status) {

    return purchaseOrderService.updatePurchaseOrderStatus(id, status);
  }

  // ---------------------------------------------------------
  // RECEIVE PURCHASE ORDER ITEMS
  // ---------------------------------------------------------

  @PostMapping("/{id}/receive")
  public PurchaseOrderResponse receivePurchaseOrderItems(
      @PathVariable Long id, @Valid @RequestBody PurchaseOrderReceiveRequest request) {

    return purchaseOrderService.receivePurchaseOrderItems(id, request);
  }

  // ---------------------------------------------------------
  // VALIDATE PAGINATION
  // ---------------------------------------------------------

  private void validatePagination(int page, int size) {

    if (page < 0 || size < 1 || size > 100) {
      throw new IllegalArgumentException(
          "Page must be non-negative and size must be between 1 and 100");
    }
  }
}
