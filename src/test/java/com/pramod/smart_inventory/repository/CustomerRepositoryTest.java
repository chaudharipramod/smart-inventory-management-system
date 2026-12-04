package com.pramod.smart_inventory.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.pramod.smart_inventory.entity.Customer;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class CustomerRepositoryTest {

  @Autowired private CustomerRepository customerRepository;

  private Customer activeCustomer1;
  private Customer activeCustomer2;
  private Customer inactiveCustomer;

  @BeforeEach
  void setUp() {
    customerRepository.deleteAll();

    activeCustomer1 = createCustomer("Alice Johnson", "alice@example.com", true);

    activeCustomer2 = createCustomer("Bob Smith", "bob@example.com", true);

    inactiveCustomer = createCustomer("Charlie Brown", "charlie@example.com", false);

    customerRepository.saveAllAndFlush(List.of(activeCustomer1, activeCustomer2, inactiveCustomer));
  }

  private Customer createCustomer(String name, String email, boolean active) {
    Customer customer = new Customer();

    customer.setName(name);
    customer.setEmail(email);
    customer.setPhone("9876543210");
    customer.setAddress("Mumbai, Maharashtra");
    customer.setActive(active);

    return customer;
  }

  @Test
  @DisplayName("Should find customer by email")
  void findByEmailIgnoreCaseShouldReturnCustomer() {
    Optional<Customer> result = customerRepository.findByEmailIgnoreCase("alice@example.com");

    assertThat(result).isPresent();
    assertThat(result.get().getName()).isEqualTo("Alice Johnson");
  }

  @Test
  @DisplayName("Should find customer by email ignoring case")
  void findByEmailIgnoreCaseShouldIgnoreCase() {
    Optional<Customer> result = customerRepository.findByEmailIgnoreCase("ALICE@EXAMPLE.COM");

    assertThat(result).isPresent();
    assertThat(result.get().getEmail()).isEqualTo("alice@example.com");
  }

  @Test
  @DisplayName("Should return empty when email does not exist")
  void findByEmailIgnoreCaseShouldReturnEmpty() {
    Optional<Customer> result = customerRepository.findByEmailIgnoreCase("unknown@example.com");

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("Should return true when email exists")
  void existsByEmailIgnoreCaseShouldReturnTrue() {
    assertThat(customerRepository.existsByEmailIgnoreCase("alice@example.com")).isTrue();
  }

  @Test
  @DisplayName("Should check email existence ignoring case")
  void existsByEmailIgnoreCaseShouldIgnoreCase() {
    assertThat(customerRepository.existsByEmailIgnoreCase("ALICE@EXAMPLE.COM")).isTrue();
  }

  @Test
  @DisplayName("Should return false when email does not exist")
  void existsByEmailIgnoreCaseShouldReturnFalse() {
    assertThat(customerRepository.existsByEmailIgnoreCase("unknown@example.com")).isFalse();
  }

  @Test
  @DisplayName("Should find active customers with pagination")
  void findByActiveShouldReturnActiveCustomers() {
    Page<Customer> result = customerRepository.findByActive(true, PageRequest.of(0, 10));

    assertThat(result.getContent()).hasSize(2);
    assertThat(result.getContent()).allMatch(Customer::isActive);
    assertThat(result.getTotalElements()).isEqualTo(2);
  }

  @Test
  @DisplayName("Should find inactive customers with pagination")
  void findByActiveShouldReturnInactiveCustomers() {
    Page<Customer> result = customerRepository.findByActive(false, PageRequest.of(0, 10));

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).getName()).isEqualTo("Charlie Brown");
    assertThat(result.getContent().get(0).isActive()).isFalse();
  }

  @Test
  @DisplayName("Should respect pagination when finding customers by active status")
  void findByActiveShouldRespectPagination() {
    Page<Customer> result = customerRepository.findByActive(true, PageRequest.of(0, 1));

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getTotalElements()).isEqualTo(2);
    assertThat(result.getTotalPages()).isEqualTo(2);
  }

  @Test
  @DisplayName("Should return empty page when no customers match active status")
  void findByActiveShouldReturnEmptyPage() {
    customerRepository.deleteAll();

    Page<Customer> result = customerRepository.findByActive(true, PageRequest.of(0, 10));

    assertThat(result.getContent()).isEmpty();
    assertThat(result.getTotalElements()).isZero();
  }

  @Test
  @DisplayName("Should find customers by partial name")
  void findByNameContainingIgnoreCaseShouldReturnMatchingCustomers() {
    List<Customer> result = customerRepository.findByNameContainingIgnoreCase("Alice");

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getName()).isEqualTo("Alice Johnson");
  }

  @Test
  @DisplayName("Should search customer names ignoring case")
  void findByNameContainingIgnoreCaseShouldIgnoreCase() {
    List<Customer> result = customerRepository.findByNameContainingIgnoreCase("ALICE");

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getName()).isEqualTo("Alice Johnson");
  }

  @Test
  @DisplayName("Should find multiple customers using partial name")
  void findByNameContainingIgnoreCaseShouldReturnMultipleCustomers() {
    List<Customer> result = customerRepository.findByNameContainingIgnoreCase("o");

    assertThat(result)
        .extracting(Customer::getName)
        .containsExactlyInAnyOrder("Alice Johnson", "Bob Smith", "Charlie Brown");
  }

  @Test
  @DisplayName("Should return empty list when name does not match")
  void findByNameContainingIgnoreCaseShouldReturnEmpty() {
    List<Customer> result = customerRepository.findByNameContainingIgnoreCase("Unknown");

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("Should find active customers sorted by name ascending")
  void findByActiveTrueOrderByNameAscShouldReturnSortedCustomers() {
    List<Customer> result = customerRepository.findByActiveTrueOrderByNameAsc();

    assertThat(result).extracting(Customer::getName).containsExactly("Alice Johnson", "Bob Smith");
  }

  @Test
  @DisplayName("Should exclude inactive customers from active customer list")
  void findByActiveTrueOrderByNameAscShouldExcludeInactiveCustomers() {
    List<Customer> result = customerRepository.findByActiveTrueOrderByNameAsc();

    assertThat(result).hasSize(2);
    assertThat(result).allMatch(Customer::isActive);
  }
}
