package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.Customer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

  Optional<Customer> findByEmailIgnoreCase(String email);

  boolean existsByEmailIgnoreCase(String email);

  Page<Customer> findByActive(boolean active, Pageable pageable);

  List<Customer> findByNameContainingIgnoreCase(String name);

  List<Customer> findByActiveTrueOrderByNameAsc();
}
