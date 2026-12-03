package com.pramod.smart_inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.pramod.smart_inventory.dto.SupplierRequest;
import com.pramod.smart_inventory.dto.SupplierResponse;
import com.pramod.smart_inventory.entity.Supplier;
import com.pramod.smart_inventory.repository.SupplierRepository;
import jakarta.persistence.EntityNotFoundException;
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
class SupplierServiceTest {

  @Mock private SupplierRepository supplierRepository;

  @InjectMocks private SupplierService supplierService;

  private Supplier supplier;
  private SupplierRequest request;

  @BeforeEach
  void setUp() {

    supplier = new Supplier();
    supplier.setId(1L);
    supplier.setName("ABC Suppliers");
    supplier.setContactPerson("John");
    supplier.setEmail("abc@example.com");
    supplier.setPhone("9876543210");
    supplier.setAddress("Mumbai");
    supplier.setActive(true);

    request =
        new SupplierRequest("ABC Suppliers", "John", "abc@example.com", "9876543210", "Mumbai");
  }

  @Test
  void createSupplierSuccessfully() {

    when(supplierRepository.existsByEmailIgnoreCase(any())).thenReturn(false);

    when(supplierRepository.save(any(Supplier.class))).thenReturn(supplier);

    SupplierResponse response = supplierService.createSupplier(request);

    assertNotNull(response);
    assertEquals(1L, response.id());
    assertEquals("ABC Suppliers", response.name());
    assertEquals("abc@example.com", response.email());
    assertTrue(response.active());

    verify(supplierRepository).save(any(Supplier.class));
  }

  @Test
  void createSupplierWithDuplicateEmailThrowsException() {

    when(supplierRepository.existsByEmailIgnoreCase(any())).thenReturn(true);

    assertThrows(IllegalArgumentException.class, () -> supplierService.createSupplier(request));

    verify(supplierRepository, never()).save(any());
  }

  @Test
  void createSupplierWithNullRequestThrowsException() {

    assertThrows(IllegalArgumentException.class, () -> supplierService.createSupplier(null));
  }

  @Test
  void getSupplierByIdSuccessfully() {

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    SupplierResponse response = supplierService.getSupplierById(1L);

    assertEquals(1L, response.id());
    assertEquals("ABC Suppliers", response.name());
  }

  @Test
  void getSupplierByIdWhenNotFoundThrowsException() {

    when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> supplierService.getSupplierById(99L));
  }

  @Test
  void getSupplierWithInvalidIdThrowsException() {

    assertThrows(IllegalArgumentException.class, () -> supplierService.getSupplierById(0L));
  }

  @Test
  void getAllSuppliersSuccessfully() {

    Page<Supplier> page = new PageImpl<>(List.of(supplier));

    when(supplierRepository.findAll(any(PageRequest.class))).thenReturn(page);

    Page<SupplierResponse> response = supplierService.getAllSuppliers(PageRequest.of(0, 10));

    assertEquals(1, response.getTotalElements());
    assertEquals("ABC Suppliers", response.getContent().get(0).name());
  }

  @Test
  void getSuppliersByStatusSuccessfully() {

    Page<Supplier> page = new PageImpl<>(List.of(supplier));

    when(supplierRepository.findByActive(eq(true), any())).thenReturn(page);

    Page<SupplierResponse> response =
        supplierService.getSuppliersByStatus(true, PageRequest.of(0, 10));

    assertEquals(1, response.getTotalElements());
  }

  @Test
  void getActiveSuppliersSuccessfully() {

    when(supplierRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(supplier));

    List<SupplierResponse> response = supplierService.getActiveSuppliers();

    assertEquals(1, response.size());
    assertTrue(response.get(0).active());
  }

  @Test
  void searchSuppliersSuccessfully() {

    when(supplierRepository.findByNameContainingIgnoreCase("ABC")).thenReturn(List.of(supplier));

    List<SupplierResponse> response = supplierService.searchSuppliers("ABC");

    assertEquals(1, response.size());
    assertEquals("ABC Suppliers", response.get(0).name());
  }

  @Test
  void searchSuppliersWithBlankNameThrowsException() {

    assertThrows(IllegalArgumentException.class, () -> supplierService.searchSuppliers(" "));
  }

  @Test
  void updateSupplierSuccessfully() {

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    when(supplierRepository.existsByEmailIgnoreCase(any())).thenReturn(true);

    when(supplierRepository.findByEmailIgnoreCase(any())).thenReturn(Optional.of(supplier));

    when(supplierRepository.save(any(Supplier.class))).thenReturn(supplier);

    SupplierResponse response = supplierService.updateSupplier(1L, request);

    assertEquals(1L, response.id());
    assertEquals("ABC Suppliers", response.name());
  }

  @Test
  void updateSupplierStatusSuccessfully() {

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    when(supplierRepository.save(any(Supplier.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SupplierResponse response = supplierService.updateSupplierStatus(1L, false);

    assertFalse(response.active());
  }

  @Test
  void deleteSupplierSuccessfully() {

    when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

    supplierService.deleteSupplier(1L);

    verify(supplierRepository).delete(supplier);
  }
}
