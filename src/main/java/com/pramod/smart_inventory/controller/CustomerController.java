package com.pramod.smart_inventory.controller;

import com.pramod.smart_inventory.dto.CustomerRequest;
import com.pramod.smart_inventory.dto.CustomerResponse;
import com.pramod.smart_inventory.service.CustomerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

  private final CustomerService customerService;

  public CustomerController(CustomerService customerService) {
    this.customerService = customerService;
  }

  @PostMapping
  public ResponseEntity<CustomerResponse> createCustomer(
      @Valid @RequestBody CustomerRequest request) {
    CustomerResponse response = customerService.createCustomer(request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/{id}")
  public ResponseEntity<CustomerResponse> getCustomerById(@PathVariable Long id) {
    return ResponseEntity.ok(customerService.getCustomerById(id));
  }

  @GetMapping
  public ResponseEntity<Page<CustomerResponse>> getAllCustomers(
      @PageableDefault(size = 10, sort = "id") Pageable pageable) {
    return ResponseEntity.ok(customerService.getAllCustomers(pageable));
  }

  @GetMapping("/status/{active}")
  public ResponseEntity<Page<CustomerResponse>> getCustomersByStatus(
      @PathVariable boolean active, @PageableDefault(size = 10, sort = "id") Pageable pageable) {
    return ResponseEntity.ok(customerService.getCustomersByStatus(active, pageable));
  }

  @GetMapping("/search")
  public ResponseEntity<List<CustomerResponse>> searchCustomers(@RequestParam String name) {
    return ResponseEntity.ok(customerService.searchCustomers(name));
  }

  @GetMapping("/active")
  public ResponseEntity<List<CustomerResponse>> getActiveCustomers() {
    return ResponseEntity.ok(customerService.getActiveCustomers());
  }

  @PutMapping("/{id}")
  public ResponseEntity<CustomerResponse> updateCustomer(
      @PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
    return ResponseEntity.ok(customerService.updateCustomer(id, request));
  }

  @PatchMapping("/{id}/status")
  public ResponseEntity<CustomerResponse> updateCustomerStatus(
      @PathVariable Long id, @RequestParam boolean active) {
    return ResponseEntity.ok(customerService.updateCustomerStatus(id, active));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteCustomer(@PathVariable Long id) {
    customerService.deleteCustomer(id);

    return ResponseEntity.noContent().build();
  }
}
