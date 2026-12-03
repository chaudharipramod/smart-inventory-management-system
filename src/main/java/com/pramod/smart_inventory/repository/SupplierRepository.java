package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.Supplier;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

  Optional<Supplier> findByEmailIgnoreCase(String email);

  boolean existsByEmailIgnoreCase(String email);

  Page<Supplier> findByActive(Boolean active, Pageable pageable);

  List<Supplier> findByActiveTrueOrderByNameAsc();

  List<Supplier> findByNameContainingIgnoreCase(String name);
}
