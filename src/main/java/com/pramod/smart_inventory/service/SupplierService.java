package com.pramod.smart_inventory.service;

import com.pramod.smart_inventory.dto.SupplierRequest;
import com.pramod.smart_inventory.dto.SupplierResponse;
import com.pramod.smart_inventory.entity.Supplier;
import com.pramod.smart_inventory.repository.SupplierRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class SupplierService {

  private final SupplierRepository supplierRepository;

  public SupplierService(SupplierRepository supplierRepository) {
    this.supplierRepository = supplierRepository;
  }

  public SupplierResponse createSupplier(SupplierRequest request) {

    validateRequest(request);

    String email = normalizeEmail(request.email());

    validateUniqueEmail(email, null);

    Supplier supplier = new Supplier();

    supplier.setName(normalizeText(request.name()));
    supplier.setContactPerson(normalizeText(request.contactPerson()));
    supplier.setEmail(email);
    supplier.setPhone(normalizeText(request.phone()));
    supplier.setAddress(normalizeText(request.address()));
    supplier.setActive(true);

    return mapToResponse(supplierRepository.save(supplier));
  }

  public SupplierResponse getSupplierById(Long id) {

    return mapToResponse(findSupplier(id));
  }

  public Page<SupplierResponse> getAllSuppliers(Pageable pageable) {

    return supplierRepository.findAll(pageable).map(this::mapToResponse);
  }

  public Page<SupplierResponse> getSuppliersByStatus(Boolean active, Pageable pageable) {

    if (active == null) {
      throw new IllegalArgumentException("Supplier status is required");
    }

    return supplierRepository.findByActive(active, pageable).map(this::mapToResponse);
  }

  public List<SupplierResponse> getActiveSuppliers() {

    return supplierRepository.findByActiveTrueOrderByNameAsc().stream()
        .map(this::mapToResponse)
        .toList();
  }

  public List<SupplierResponse> searchSuppliers(String name) {

    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Supplier search name is required");
    }

    return supplierRepository.findByNameContainingIgnoreCase(name.trim()).stream()
        .map(this::mapToResponse)
        .toList();
  }

  public SupplierResponse updateSupplier(Long id, SupplierRequest request) {

    validateRequest(request);

    Supplier supplier = findSupplier(id);

    String email = normalizeEmail(request.email());

    validateUniqueEmail(email, id);

    supplier.setName(normalizeText(request.name()));
    supplier.setContactPerson(normalizeText(request.contactPerson()));
    supplier.setEmail(email);
    supplier.setPhone(normalizeText(request.phone()));
    supplier.setAddress(normalizeText(request.address()));

    return mapToResponse(supplierRepository.save(supplier));
  }

  public SupplierResponse updateSupplierStatus(Long id, Boolean active) {

    if (active == null) {
      throw new IllegalArgumentException("Supplier status is required");
    }

    Supplier supplier = findSupplier(id);

    supplier.setActive(active);

    return mapToResponse(supplierRepository.save(supplier));
  }

  public void deleteSupplier(Long id) {

    Supplier supplier = findSupplier(id);

    supplierRepository.delete(supplier);
  }

  private Supplier findSupplier(Long id) {

    if (id == null || id <= 0) {
      throw new IllegalArgumentException("Supplier ID must be positive");
    }

    return supplierRepository
        .findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Supplier not found with ID: " + id));
  }

  private void validateRequest(SupplierRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Supplier request cannot be null");
    }
  }

  private void validateUniqueEmail(String email, Long currentId) {

    if (email == null) {
      return;
    }

    boolean duplicate;

    if (currentId == null) {
      duplicate = supplierRepository.existsByEmailIgnoreCase(email);
    } else {
      duplicate =
          supplierRepository.existsByEmailIgnoreCase(email)
              && supplierRepository
                  .findByEmailIgnoreCase(email)
                  .map(supplier -> !supplier.getId().equals(currentId))
                  .orElse(false);
    }

    if (duplicate) {
      throw new IllegalArgumentException("Supplier email already exists: " + email);
    }
  }

  private String normalizeEmail(String email) {

    if (email == null || email.isBlank()) {
      return null;
    }

    return email.trim().toLowerCase(Locale.ROOT);
  }

  private String normalizeText(String value) {

    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }

  private SupplierResponse mapToResponse(Supplier supplier) {

    return new SupplierResponse(
        supplier.getId(),
        supplier.getName(),
        supplier.getContactPerson(),
        supplier.getEmail(),
        supplier.getPhone(),
        supplier.getAddress(),
        supplier.getActive(),
        supplier.getCreatedAt(),
        supplier.getUpdatedAt());
  }
}
