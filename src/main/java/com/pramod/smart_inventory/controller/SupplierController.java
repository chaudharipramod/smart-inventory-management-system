package com.pramod.smart_inventory.controller;

import com.pramod.smart_inventory.dto.SupplierRequest;
import com.pramod.smart_inventory.dto.SupplierResponse;
import com.pramod.smart_inventory.service.SupplierService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/suppliers")
public class SupplierController {

  private final SupplierService supplierService;

  public SupplierController(SupplierService supplierService) {
    this.supplierService = supplierService;
  }

  // Create supplier
  @PostMapping
  public ResponseEntity<SupplierResponse> createSupplier(
      @Valid @RequestBody SupplierRequest request) {

    SupplierResponse response = supplierService.createSupplier(request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  // Get supplier by ID
  @GetMapping("/{id}")
  public ResponseEntity<SupplierResponse> getSupplierById(@PathVariable Long id) {

    return ResponseEntity.ok(supplierService.getSupplierById(id));
  }

  // Get all suppliers with pagination
  @GetMapping
  public ResponseEntity<Page<SupplierResponse>> getAllSuppliers(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size,
      @RequestParam(defaultValue = "id") String sortBy,
      @RequestParam(defaultValue = "asc") String direction) {

    validatePagination(page, size);

    Sort sort =
        direction.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();

    Pageable pageable = PageRequest.of(page, size, sort);

    return ResponseEntity.ok(supplierService.getAllSuppliers(pageable));
  }

  // Get suppliers by active status
  @GetMapping("/status")
  public ResponseEntity<Page<SupplierResponse>> getSuppliersByStatus(
      @RequestParam Boolean active,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {

    validatePagination(page, size);

    Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());

    return ResponseEntity.ok(supplierService.getSuppliersByStatus(active, pageable));
  }

  // Get all active suppliers
  @GetMapping("/active")
  public ResponseEntity<List<SupplierResponse>> getActiveSuppliers() {

    return ResponseEntity.ok(supplierService.getActiveSuppliers());
  }

  // Search suppliers by name
  @GetMapping("/search")
  public ResponseEntity<List<SupplierResponse>> searchSuppliers(@RequestParam String name) {

    return ResponseEntity.ok(supplierService.searchSuppliers(name));
  }

  // Update supplier
  @PutMapping("/{id}")
  public ResponseEntity<SupplierResponse> updateSupplier(
      @PathVariable Long id, @Valid @RequestBody SupplierRequest request) {

    return ResponseEntity.ok(supplierService.updateSupplier(id, request));
  }

  // Activate or deactivate supplier
  @PatchMapping("/{id}/status")
  public ResponseEntity<SupplierResponse> updateSupplierStatus(
      @PathVariable Long id, @RequestParam Boolean active) {

    return ResponseEntity.ok(supplierService.updateSupplierStatus(id, active));
  }

  // Delete supplier
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteSupplier(@PathVariable Long id) {

    supplierService.deleteSupplier(id);

    return ResponseEntity.noContent().build();
  }

  private void validatePagination(int page, int size) {

    if (page < 0) {
      throw new IllegalArgumentException("Page number cannot be negative");
    }

    if (size < 1 || size > 100) {
      throw new IllegalArgumentException("Page size must be between 1 and 100");
    }
  }
}
