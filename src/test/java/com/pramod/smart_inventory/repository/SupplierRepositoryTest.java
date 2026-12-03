package com.pramod.smart_inventory.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.pramod.smart_inventory.entity.Supplier;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class SupplierRepositoryTest {

  @Autowired private SupplierRepository supplierRepository;

  private Supplier supplier;

  @BeforeEach
  void setUp() {

    supplierRepository.deleteAll();

    supplier = new Supplier();
    supplier.setName("ABC Suppliers");
    supplier.setContactPerson("John");
    supplier.setEmail("abc@example.com");
    supplier.setPhone("9876543210");
    supplier.setAddress("Mumbai");
    supplier.setActive(true);

    supplierRepository.save(supplier);
  }

  @Test
  void saveSupplierSuccessfully() {

    Supplier saved = supplierRepository.save(createSupplier("XYZ Suppliers", "xyz@example.com"));

    assertNotNull(saved.getId());
    assertEquals("XYZ Suppliers", saved.getName());
  }

  @Test
  void findSupplierByIdSuccessfully() {

    Optional<Supplier> result = supplierRepository.findById(supplier.getId());

    assertTrue(result.isPresent());
    assertEquals("ABC Suppliers", result.get().getName());
  }

  @Test
  void findByEmailIgnoreCaseSuccessfully() {

    Optional<Supplier> result = supplierRepository.findByEmailIgnoreCase("ABC@EXAMPLE.COM");

    assertTrue(result.isPresent());
    assertEquals("ABC Suppliers", result.get().getName());
  }

  @Test
  void existsByEmailIgnoreCaseSuccessfully() {

    assertTrue(supplierRepository.existsByEmailIgnoreCase("ABC@EXAMPLE.COM"));

    assertFalse(supplierRepository.existsByEmailIgnoreCase("missing@example.com"));
  }

  @Test
  void findByActiveSuccessfully() {

    Page<Supplier> result = supplierRepository.findByActive(true, PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertTrue(result.getContent().get(0).getActive());
  }

  @Test
  void findActiveSuppliersOrderedByName() {

    supplierRepository.save(createSupplier("XYZ Suppliers", "xyz@example.com"));

    List<Supplier> result = supplierRepository.findByActiveTrueOrderByNameAsc();

    assertEquals(2, result.size());
    assertEquals("ABC Suppliers", result.get(0).getName());
    assertEquals("XYZ Suppliers", result.get(1).getName());
  }

  @Test
  void findByNameContainingIgnoreCaseSuccessfully() {

    List<Supplier> result = supplierRepository.findByNameContainingIgnoreCase("abc");

    assertEquals(1, result.size());
    assertEquals("ABC Suppliers", result.get(0).getName());
  }

  @Test
  void updateSupplierSuccessfully() {

    supplier.setName("Updated Suppliers");

    Supplier updated = supplierRepository.save(supplier);

    assertEquals("Updated Suppliers", updated.getName());
  }

  @Test
  void deleteSupplierSuccessfully() {

    Long id = supplier.getId();

    supplierRepository.delete(supplier);

    assertFalse(supplierRepository.existsById(id));
  }

  @Test
  void findAllSuppliersSuccessfully() {

    List<Supplier> result = supplierRepository.findAll();

    assertEquals(1, result.size());
  }

  private Supplier createSupplier(String name, String email) {

    Supplier newSupplier = new Supplier();

    newSupplier.setName(name);
    newSupplier.setEmail(email);
    newSupplier.setActive(true);

    return newSupplier;
  }
}
