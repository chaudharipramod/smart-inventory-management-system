package com.pramod.smart_inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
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
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

  @Mock private ProductRepository productRepository;

  @InjectMocks private ProductService productService;

  private Product product;

  @BeforeEach
  void setUp() {
    product = new Product();
    product.setId(1L);
    product.setSku("LAPTOP-001");
    product.setName("Dell Laptop");
    product.setDescription("Business laptop");
    product.setPrice(new BigDecimal("55000.00"));
    product.setQuantity(25);
    product.setMinimumStockLevel(5);
    product.setActive(true);
  }

  @Test
  void createProductSuccessfully() {
    when(productRepository.existsBySku("LAPTOP-001")).thenReturn(false);

    when(productRepository.save(any(Product.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    Product result = productService.createProduct(product);

    assertNotNull(result);
    assertEquals("LAPTOP-001", result.getSku());
    assertEquals("Dell Laptop", result.getName());

    verify(productRepository).save(product);
  }

  @Test
  void createProductNormalizesSku() {
    product.setSku(" laptop-001 ");

    when(productRepository.existsBySku("LAPTOP-001")).thenReturn(false);

    when(productRepository.save(any(Product.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    Product result = productService.createProduct(product);

    assertEquals("LAPTOP-001", result.getSku());
  }

  @Test
  void createProductWithDuplicateSkuThrowsException() {
    when(productRepository.existsBySku("LAPTOP-001")).thenReturn(true);

    assertThrows(IllegalArgumentException.class, () -> productService.createProduct(product));

    verify(productRepository, never()).save(any());
  }

  @Test
  void createProductWithNullThrowsException() {
    assertThrows(IllegalArgumentException.class, () -> productService.createProduct(null));
  }

  @Test
  void createProductWithInvalidPriceThrowsException() {
    product.setPrice(BigDecimal.ZERO);

    assertThrows(IllegalArgumentException.class, () -> productService.createProduct(product));

    verify(productRepository, never()).save(any());
  }

  @Test
  void createProductWithNegativeQuantityThrowsException() {
    product.setQuantity(-1);

    assertThrows(IllegalArgumentException.class, () -> productService.createProduct(product));
  }

  @Test
  void getProductByIdSuccessfully() {
    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    Product result = productService.getProductById(1L);

    assertNotNull(result);
    assertEquals(1L, result.getId());
    assertEquals("LAPTOP-001", result.getSku());
  }

  @Test
  void getProductByIdWhenNotFoundThrowsException() {
    when(productRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> productService.getProductById(99L));
  }

  @Test
  void getAllProductsSuccessfully() {
    Pageable pageable = PageRequest.of(0, 10);

    Page<Product> page = new PageImpl<>(List.of(product), pageable, 1);

    when(productRepository.findAll(pageable)).thenReturn(page);

    Page<Product> result = productService.getAllProducts(pageable);

    assertEquals(1, result.getTotalElements());
    assertEquals("Dell Laptop", result.getContent().get(0).getName());
  }

  @Test
  void updateProductSuccessfully() {
    Product updated = new Product();
    updated.setSku("LAPTOP-001");
    updated.setName("Updated Dell Laptop");
    updated.setDescription("Updated description");
    updated.setPrice(new BigDecimal("52000.00"));
    updated.setQuantity(40);
    updated.setMinimumStockLevel(10);
    updated.setActive(true);

    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    when(productRepository.existsBySkuAndIdNot("LAPTOP-001", 1L)).thenReturn(false);

    when(productRepository.save(any(Product.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    Product result = productService.updateProduct(1L, updated);

    assertEquals("Updated Dell Laptop", result.getName());
    assertEquals(new BigDecimal("52000.00"), result.getPrice());
    assertEquals(40, result.getQuantity());
    assertEquals(10, result.getMinimumStockLevel());

    verify(productRepository).save(product);
  }

  @Test
  void updateProductWithDuplicateSkuThrowsException() {
    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    when(productRepository.existsBySkuAndIdNot("OTHER-001", 1L)).thenReturn(true);

    product.setSku("OTHER-001");

    assertThrows(IllegalArgumentException.class, () -> productService.updateProduct(1L, product));
  }

  @Test
  void deleteProductSuccessfully() {
    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    productService.deleteProduct(1L);

    verify(productRepository).delete(product);
  }

  @Test
  void deleteProductWhenNotFoundThrowsException() {
    when(productRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> productService.deleteProduct(99L));

    verify(productRepository, never()).delete(any());
  }
}
