package com.pramod.smart_inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LowStockServiceTest {

  private ProductRepository productRepository;
  private LowStockService lowStockService;

  @BeforeEach
  void setUp() {
    productRepository = mock(ProductRepository.class);
    lowStockService = new LowStockService(productRepository);
  }

  private Product createProduct(
      Long id, Integer quantity, Integer minimumStockLevel, Boolean active) {

    Product product = new Product();
    product.setId(id);
    product.setQuantity(quantity);
    product.setMinimumStockLevel(minimumStockLevel);
    product.setActive(active);

    return product;
  }

  @Test
  void getLowStockProductsShouldReturnProducts() {
    Product product = createProduct(1L, 5, 10, true);

    when(productRepository.findLowStockProducts()).thenReturn(List.of(product));

    List<Product> result = lowStockService.getLowStockProducts();

    assertEquals(1, result.size());
    assertEquals(5, result.get(0).getQuantity());

    verify(productRepository).findLowStockProducts();
  }

  @Test
  void getLowStockProductsShouldReturnEmptyList() {
    when(productRepository.findLowStockProducts()).thenReturn(List.of());

    List<Product> result = lowStockService.getLowStockProducts();

    assertTrue(result.isEmpty());
  }

  @Test
  void getLowStockCountShouldReturnCount() {
    when(productRepository.countLowStockProducts()).thenReturn(5L);

    long result = lowStockService.getLowStockCount();

    assertEquals(5L, result);
  }

  @Test
  void getProductStockStatusShouldReturnActiveProduct() {
    Product product = createProduct(1L, 5, 10, true);

    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    Product result = lowStockService.getProductStockStatus(1L);

    assertNotNull(result);
    assertEquals(1L, result.getId());
    assertTrue(result.getActive());
  }

  @Test
  void getProductStockStatusShouldRejectNullId() {
    assertThrows(IllegalArgumentException.class, () -> lowStockService.getProductStockStatus(null));
  }

  @Test
  void getProductStockStatusShouldRejectInvalidId() {
    assertThrows(IllegalArgumentException.class, () -> lowStockService.getProductStockStatus(0L));

    assertThrows(IllegalArgumentException.class, () -> lowStockService.getProductStockStatus(-1L));
  }

  @Test
  void getProductStockStatusShouldThrowWhenProductNotFound() {
    when(productRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> lowStockService.getProductStockStatus(99L));
  }

  @Test
  void getProductStockStatusShouldRejectInactiveProduct() {
    Product product = createProduct(1L, 5, 10, false);

    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    assertThrows(IllegalArgumentException.class, () -> lowStockService.getProductStockStatus(1L));
  }

  @Test
  void isLowStockShouldReturnTrueWhenQuantityIsBelowMinimum() {
    Product product = createProduct(1L, 5, 10, true);

    assertTrue(lowStockService.isLowStock(product));
  }

  @Test
  void isLowStockShouldReturnTrueWhenQuantityEqualsMinimum() {
    Product product = createProduct(1L, 10, 10, true);

    assertTrue(lowStockService.isLowStock(product));
  }

  @Test
  void isLowStockShouldReturnFalseWhenQuantityIsAboveMinimum() {
    Product product = createProduct(1L, 15, 10, true);

    assertFalse(lowStockService.isLowStock(product));
  }

  @Test
  void isLowStockShouldReturnFalseForInactiveProduct() {
    Product product = createProduct(1L, 2, 10, false);

    assertFalse(lowStockService.isLowStock(product));
  }

  @Test
  void isLowStockShouldThrowWhenProductIsNull() {
    assertThrows(IllegalArgumentException.class, () -> lowStockService.isLowStock(null));
  }
}
