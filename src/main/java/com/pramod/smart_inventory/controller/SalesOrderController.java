package com.pramod.smart_inventory.controller;

import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.dto.SalesOrderResponse;
import com.pramod.smart_inventory.entity.SalesOrderStatus;
import com.pramod.smart_inventory.service.SalesOrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sales-orders")
public class SalesOrderController {

  private final SalesOrderService salesOrderService;

  public SalesOrderController(SalesOrderService salesOrderService) {
    this.salesOrderService = salesOrderService;
  }

  // CREATE SALES ORDER
  @PostMapping
  public ResponseEntity<SalesOrderResponse> createSalesOrder(
      @Valid @RequestBody SalesOrderRequest request) {

    SalesOrderResponse response = salesOrderService.createSalesOrder(request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  // GET SALES ORDER BY ID
  @GetMapping("/{id}")
  public ResponseEntity<SalesOrderResponse> getSalesOrderById(@PathVariable Long id) {

    return ResponseEntity.ok(salesOrderService.getSalesOrderById(id));
  }

  // GET ALL SALES ORDERS
  @GetMapping
  public ResponseEntity<Page<SalesOrderResponse>> getAllSalesOrders(Pageable pageable) {

    return ResponseEntity.ok(salesOrderService.getAllSalesOrders(pageable));
  }

  // GET ORDERS BY CUSTOMER
  @GetMapping("/customer/{customerId}")
  public ResponseEntity<Page<SalesOrderResponse>> getOrdersByCustomer(
      @PathVariable Long customerId, Pageable pageable) {

    return ResponseEntity.ok(salesOrderService.getOrdersByCustomer(customerId, pageable));
  }

  // GET ORDERS BY STATUS
  @GetMapping("/status/{status}")
  public ResponseEntity<Page<SalesOrderResponse>> getOrdersByStatus(
      @PathVariable SalesOrderStatus status, Pageable pageable) {

    return ResponseEntity.ok(salesOrderService.getOrdersByStatus(status, pageable));
  }

  // CONFIRM SALES ORDER
  @PatchMapping("/{id}/confirm")
  public ResponseEntity<SalesOrderResponse> confirmSalesOrder(@PathVariable Long id) {

    return ResponseEntity.ok(salesOrderService.confirmSalesOrder(id));
  }

  // CANCEL SALES ORDER
  @PatchMapping("/{id}/cancel")
  public ResponseEntity<SalesOrderResponse> cancelSalesOrder(@PathVariable Long id) {

    return ResponseEntity.ok(salesOrderService.cancelSalesOrder(id));
  }
}
