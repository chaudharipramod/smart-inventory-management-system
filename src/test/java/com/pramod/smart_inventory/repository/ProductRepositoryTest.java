package com.pramod.smart_inventory.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.pramod.smart_inventory.entity.Product;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class ProductRepositoryTest {

  @Autowired private ProductRepository productRepository;

  private Product createProduct(String sku, String name, BigDecimal price, int quantity) {

    Product product = new Product();

    product.setSku(sku);
    product.setName(name);
    product.setDescription("Test product");
    product.setPrice(price);
    product.setQuantity(quantity);
    product.setMinimumStockLevel(5);
    product.setActive(true);

    return product;
  }

  @Test
  void saveProductSuccessfully() {
    Product product = createProduct("LAPTOP-001", "Dell Laptop", new BigDecimal("55000.00"), 25);

    Product saved = productRepository.saveAndFlush(product);

    assertNotNull(saved.getId());
    assertEquals("LAPTOP-001", saved.getSku());
    assertEquals("Dell Laptop", saved.getName());
    assertNotNull(saved.getCreatedAt());
    assertNotNull(saved.getUpdatedAt());
  }

  @Test
  void findProductByIdSuccessfully() {
    Product saved =
        productRepository.saveAndFlush(
            createProduct("LAPTOP-002", "HP Laptop", new BigDecimal("45000.00"), 15));

    Optional<Product> result = productRepository.findById(saved.getId());

    assertTrue(result.isPresent());
    assertEquals("HP Laptop", result.get().getName());
  }

  @Test
  void findProductBySkuSuccessfully() {
    productRepository.saveAndFlush(
        createProduct("MOUSE-001", "Wireless Mouse", new BigDecimal("1200.00"), 50));

    Optional<Product> result = productRepository.findBySku("MOUSE-001");

    assertTrue(result.isPresent());
    assertEquals("Wireless Mouse", result.get().getName());
  }

  @Test
  void existsBySkuReturnsTrue() {
    productRepository.saveAndFlush(
        createProduct("KEYBOARD-001", "Mechanical Keyboard", new BigDecimal("2500.00"), 20));

    assertTrue(productRepository.existsBySku("KEYBOARD-001"));
    assertFalse(productRepository.existsBySku("UNKNOWN-001"));
  }

  @Test
  void existsBySkuAndIdNotReturnsCorrectResult() {
    Product first =
        productRepository.saveAndFlush(
            createProduct("MONITOR-001", "Dell Monitor", new BigDecimal("15000.00"), 10));

    Product second =
        productRepository.saveAndFlush(
            createProduct("MONITOR-002", "HP Monitor", new BigDecimal("18000.00"), 8));

    assertFalse(productRepository.existsBySkuAndIdNot("MONITOR-001", first.getId()));

    assertTrue(productRepository.existsBySkuAndIdNot("MONITOR-001", second.getId()));
  }

  @Test
  void findAllProductsWithPagination() {
    productRepository.saveAndFlush(
        createProduct("PHONE-001", "Samsung Phone", new BigDecimal("20000.00"), 12));

    productRepository.saveAndFlush(
        createProduct("PHONE-002", "OnePlus Phone", new BigDecimal("30000.00"), 18));

    productRepository.saveAndFlush(
        createProduct("PHONE-003", "Pixel Phone", new BigDecimal("40000.00"), 7));

    Page<Product> result = productRepository.findAll(PageRequest.of(0, 2));

    assertEquals(3, result.getTotalElements());
    assertEquals(2, result.getContent().size());
    assertEquals(2, result.getTotalPages());
  }

  @Test
  void updateProductSuccessfully() {
    Product saved =
        productRepository.saveAndFlush(
            createProduct("TABLET-001", "Samsung Tablet", new BigDecimal("25000.00"), 10));

    saved.setPrice(new BigDecimal("23000.00"));
    saved.setQuantity(20);

    Product updated = productRepository.saveAndFlush(saved);

    assertEquals(new BigDecimal("23000.00"), updated.getPrice());
    assertEquals(20, updated.getQuantity());
  }

  @Test
  void deleteProductSuccessfully() {
    Product saved =
        productRepository.saveAndFlush(
            createProduct("PRINTER-001", "HP Printer", new BigDecimal("12000.00"), 5));

    Long id = saved.getId();

    productRepository.delete(saved);
    productRepository.flush();

    assertFalse(productRepository.existsById(id));
  }

  @Test
  void duplicateSkuCannotBeSaved() {
    productRepository.saveAndFlush(
        createProduct("DUPLICATE-001", "First Product", new BigDecimal("1000.00"), 10));

    Product duplicate =
        createProduct("DUPLICATE-001", "Second Product", new BigDecimal("2000.00"), 20);

    assertThrows(
        DataIntegrityViolationException.class, () -> productRepository.saveAndFlush(duplicate));
  }
}
