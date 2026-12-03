package com.pramod.smart_inventory.service;

import com.pramod.smart_inventory.dto.CustomerRequest;
import com.pramod.smart_inventory.dto.CustomerResponse;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.repository.CustomerRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {

  private final CustomerRepository customerRepository;

  public CustomerService(CustomerRepository customerRepository) {
    this.customerRepository = customerRepository;
  }

  @Transactional
  public CustomerResponse createCustomer(CustomerRequest request) {
    validateRequest(request);

    String email = normalizeEmail(request.email());

    if (email != null && customerRepository.existsByEmailIgnoreCase(email)) {
      throw new IllegalArgumentException("A customer with this email already exists");
    }

    Customer customer = new Customer();
    customer.setName(request.name().trim());
    customer.setEmail(email);
    customer.setPhone(normalizePhone(request.phone()));
    customer.setAddress(normalizeAddress(request.address()));
    customer.setActive(true);

    return mapToResponse(customerRepository.save(customer));
  }

  public CustomerResponse getCustomerById(Long id) {
    return mapToResponse(findCustomerById(id));
  }

  public Page<CustomerResponse> getAllCustomers(Pageable pageable) {
    validatePageable(pageable);

    return customerRepository.findAll(pageable).map(this::mapToResponse);
  }

  public Page<CustomerResponse> getCustomersByStatus(boolean active, Pageable pageable) {
    validatePageable(pageable);

    return customerRepository.findByActive(active, pageable).map(this::mapToResponse);
  }

  public List<CustomerResponse> searchCustomers(String name) {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Search name cannot be empty");
    }

    return customerRepository.findByNameContainingIgnoreCase(name.trim()).stream()
        .map(this::mapToResponse)
        .toList();
  }

  public List<CustomerResponse> getActiveCustomers() {
    return customerRepository.findByActiveTrueOrderByNameAsc().stream()
        .map(this::mapToResponse)
        .toList();
  }

  @Transactional
  public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
    validateRequest(request);

    Customer customer = findCustomerById(id);

    String email = normalizeEmail(request.email());

    if (email != null
        && customerRepository.existsByEmailIgnoreCase(email)
        && !email.equalsIgnoreCase(customer.getEmail())) {
      throw new IllegalArgumentException("A customer with this email already exists");
    }

    customer.setName(request.name().trim());
    customer.setEmail(email);
    customer.setPhone(normalizePhone(request.phone()));
    customer.setAddress(normalizeAddress(request.address()));

    return mapToResponse(customerRepository.save(customer));
  }

  @Transactional
  public CustomerResponse updateCustomerStatus(Long id, boolean active) {
    Customer customer = findCustomerById(id);
    customer.setActive(active);

    return mapToResponse(customerRepository.save(customer));
  }

  @Transactional
  public void deleteCustomer(Long id) {
    Customer customer = findCustomerById(id);
    customerRepository.delete(customer);
  }

  private Customer findCustomerById(Long id) {
    if (id == null || id <= 0) {
      throw new IllegalArgumentException("Customer ID must be a positive number");
    }

    return customerRepository
        .findById(id)
        .orElseThrow(() -> new IllegalArgumentException("Customer not found with ID: " + id));
  }

  private void validateRequest(CustomerRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Customer request cannot be null");
    }
  }

  private void validatePageable(Pageable pageable) {
    if (pageable == null || pageable.isUnpaged()) {
      throw new IllegalArgumentException("Pagination is required");
    }

    if (pageable.getPageSize() > 100) {
      throw new IllegalArgumentException("Page size cannot exceed 100");
    }
  }

  private String normalizeEmail(String email) {
    if (email == null || email.isBlank()) {
      return null;
    }

    return email.trim().toLowerCase(Locale.ROOT);
  }

  private String normalizePhone(String phone) {
    if (phone == null || phone.isBlank()) {
      return null;
    }

    return phone.trim();
  }

  private String normalizeAddress(String address) {
    if (address == null || address.isBlank()) {
      return null;
    }

    return address.trim();
  }

  private CustomerResponse mapToResponse(Customer customer) {
    return new CustomerResponse(
        customer.getId(),
        customer.getName(),
        customer.getEmail(),
        customer.getPhone(),
        customer.getAddress(),
        customer.isActive(),
        customer.getCreatedAt(),
        customer.getUpdatedAt());
  }
}
