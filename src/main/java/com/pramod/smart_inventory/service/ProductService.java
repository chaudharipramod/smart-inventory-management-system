package com.pramod.smart_inventory.service;

import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

  private final ProductRepository productRepository;

  public ProductService(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  public Product createProduct(Product product) {
    validateProduct(product);

    String sku = normalizeSku(product.getSku());

    if (productRepository.existsBySku(sku)) {
      throw new IllegalArgumentException("Product SKU already exists: " + sku);
    }

    product.setSku(sku);
    return productRepository.save(product);
  }

  @Transactional(readOnly = true)
  public Product getProductById(Long id) {
    return productRepository
        .findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
  }

  @Transactional(readOnly = true)
  public Page<Product> getAllProducts(Pageable pageable) {
    return productRepository.findAll(pageable);
  }

  public Product updateProduct(Long id, Product updatedProduct) {
    validateProduct(updatedProduct);

    Product existing = getProductById(id);

    String sku = normalizeSku(updatedProduct.getSku());

    if (productRepository.existsBySkuAndIdNot(sku, id)) {
      throw new IllegalArgumentException("Product SKU already exists: " + sku);
    }

    existing.setSku(sku);
    existing.setName(updatedProduct.getName().trim());
    existing.setDescription(updatedProduct.getDescription());
    existing.setPrice(updatedProduct.getPrice());
    existing.setQuantity(updatedProduct.getQuantity());
    existing.setMinimumStockLevel(updatedProduct.getMinimumStockLevel());
    existing.setActive(updatedProduct.getActive());

    return productRepository.save(existing);
  }

  public void deleteProduct(Long id) {
    Product product = getProductById(id);
    productRepository.delete(product);
  }

  private void validateProduct(Product product) {
    if (product == null) {
      throw new IllegalArgumentException("Product cannot be null");
    }

    if (product.getSku() == null || product.getSku().isBlank()) {
      throw new IllegalArgumentException("SKU is required");
    }

    if (product.getName() == null || product.getName().isBlank()) {
      throw new IllegalArgumentException("Product name is required");
    }

    if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Price must be greater than zero");
    }

    if (product.getQuantity() == null || product.getQuantity() < 0) {
      throw new IllegalArgumentException("Quantity cannot be negative");
    }

    if (product.getMinimumStockLevel() == null || product.getMinimumStockLevel() < 0) {
      throw new IllegalArgumentException("Minimum stock level cannot be negative");
    }
  }

  private String normalizeSku(String sku) {
    return sku.trim().toUpperCase();
  }
}
