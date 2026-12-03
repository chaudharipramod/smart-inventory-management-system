package com.pramod.smart_inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.pramod.smart_inventory.dto.CustomerRequest;
import com.pramod.smart_inventory.dto.CustomerResponse;
import com.pramod.smart_inventory.entity.Customer;
import com.pramod.smart_inventory.repository.CustomerRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

  @Mock private CustomerRepository customerRepository;

  @InjectMocks private CustomerService customerService;

  private Customer customer;
  private CustomerRequest request;

  @BeforeEach
  void setUp() {
    request =
        new CustomerRequest(
            "Pramod Chaudhari", "pramod@example.com", "9876543210", "Aurangabad, Maharashtra");

    customer = new Customer();
    customer.setId(1L);
    customer.setName("Pramod Chaudhari");
    customer.setEmail("pramod@example.com");
    customer.setPhone("9876543210");
    customer.setAddress("Aurangabad, Maharashtra");
    customer.setActive(true);
  }

  @Test
  void createCustomer_shouldReturnCustomerResponse() {
    when(customerRepository.existsByEmailIgnoreCase("pramod@example.com")).thenReturn(false);

    when(customerRepository.save(any(Customer.class)))
        .thenAnswer(
            invocation -> {
              Customer saved = invocation.getArgument(0);
              saved.setId(1L);
              return saved;
            });

    CustomerResponse response = customerService.createCustomer(request);

    assertNotNull(response);
    assertEquals(1L, response.id());
    assertEquals("Pramod Chaudhari", response.name());
    assertEquals("pramod@example.com", response.email());
    assertEquals("9876543210", response.phone());
    assertEquals("Aurangabad, Maharashtra", response.address());
    assertTrue(response.active());

    verify(customerRepository).save(any(Customer.class));
  }

  @Test
  void createCustomer_shouldRejectDuplicateEmail() {
    when(customerRepository.existsByEmailIgnoreCase("pramod@example.com")).thenReturn(true);

    assertThrows(IllegalArgumentException.class, () -> customerService.createCustomer(request));

    verify(customerRepository, never()).save(any(Customer.class));
  }

  @Test
  void getCustomerById_shouldReturnCustomer() {
    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    CustomerResponse response = customerService.getCustomerById(1L);

    assertNotNull(response);
    assertEquals(1L, response.id());
    assertEquals("Pramod Chaudhari", response.name());
    assertEquals("pramod@example.com", response.email());

    verify(customerRepository).findById(1L);
  }

  @Test
  void getCustomerById_shouldThrowWhenCustomerNotFound() {
    when(customerRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(IllegalArgumentException.class, () -> customerService.getCustomerById(99L));
  }

  @Test
  void getAllCustomers_shouldReturnPagedCustomers() {
    PageRequest pageable = PageRequest.of(0, 10);
    Page<Customer> customerPage = new PageImpl<>(List.of(customer), pageable, 1);

    when(customerRepository.findAll(pageable)).thenReturn(customerPage);

    Page<CustomerResponse> result = customerService.getAllCustomers(pageable);

    assertEquals(1, result.getTotalElements());
    assertEquals(1, result.getContent().size());
    assertEquals("Pramod Chaudhari", result.getContent().get(0).name());

    verify(customerRepository).findAll(pageable);
  }

  @Test
  void getCustomersByStatus_shouldReturnMatchingCustomers() {
    PageRequest pageable = PageRequest.of(0, 10);
    Page<Customer> customerPage = new PageImpl<>(List.of(customer), pageable, 1);

    when(customerRepository.findByActive(true, pageable)).thenReturn(customerPage);

    Page<CustomerResponse> result = customerService.getCustomersByStatus(true, pageable);

    assertEquals(1, result.getTotalElements());
    assertTrue(result.getContent().get(0).active());

    verify(customerRepository).findByActive(true, pageable);
  }

  @Test
  void searchCustomers_shouldReturnMatchingCustomers() {
    when(customerRepository.findByNameContainingIgnoreCase("Pramod")).thenReturn(List.of(customer));

    List<CustomerResponse> result = customerService.searchCustomers("Pramod");

    assertEquals(1, result.size());
    assertEquals("Pramod Chaudhari", result.get(0).name());

    verify(customerRepository).findByNameContainingIgnoreCase("Pramod");
  }

  @Test
  void getActiveCustomers_shouldReturnActiveCustomers() {
    when(customerRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(customer));

    List<CustomerResponse> result = customerService.getActiveCustomers();

    assertEquals(1, result.size());
    assertTrue(result.get(0).active());

    verify(customerRepository).findByActiveTrueOrderByNameAsc();
  }

  @Test
  void updateCustomer_shouldUpdateCustomerDetails() {
    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    when(customerRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);

    when(customerRepository.save(any(Customer.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    CustomerRequest updateRequest =
        new CustomerRequest(
            "Updated Customer", "new@example.com", "9123456780", "Pune, Maharashtra");

    CustomerResponse response = customerService.updateCustomer(1L, updateRequest);

    assertEquals("Updated Customer", response.name());
    assertEquals("new@example.com", response.email());
    assertEquals("9123456780", response.phone());
    assertEquals("Pune, Maharashtra", response.address());

    verify(customerRepository).save(customer);
  }

  @Test
  void updateCustomerStatus_shouldUpdateActiveStatus() {
    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    when(customerRepository.save(any(Customer.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    CustomerResponse response = customerService.updateCustomerStatus(1L, false);

    assertFalse(response.active());

    verify(customerRepository).save(customer);
  }

  @Test
  void deleteCustomer_shouldDeleteExistingCustomer() {
    when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

    customerService.deleteCustomer(1L);

    verify(customerRepository).delete(customer);
  }

  @Test
  void deleteCustomer_shouldThrowWhenCustomerNotFound() {
    when(customerRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(IllegalArgumentException.class, () -> customerService.deleteCustomer(99L));

    verify(customerRepository, never()).delete(any(Customer.class));
  }
}
