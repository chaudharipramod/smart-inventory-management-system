package com.pramod.smart_inventory.service;

import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LowStockService {

  private final ProductRepository productRepository;

  public LowStockService(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  public List<Product> getLowStockProducts() {
    return productRepository.findLowStockProducts();
  }

  public long getLowStockCount() {
    return productRepository.countLowStockProducts();
  }

  public Product getProductStockStatus(Long productId) {

    if (productId == null || productId <= 0) {
      throw new IllegalArgumentException("Product ID must be positive");
    }

    Product product =
        productRepository
            .findById(productId)
            .orElseThrow(() -> new EntityNotFoundException("Product not found: " + productId));

    if (!Boolean.TRUE.equals(product.getActive())) {
      throw new IllegalArgumentException("Inactive products do not have an active stock status");
    }

    return product;
  }

  public boolean isLowStock(Product product) {

    if (product == null) {
      throw new IllegalArgumentException("Product cannot be null");
    }

    return Boolean.TRUE.equals(product.getActive())
        && product.getQuantity() <= product.getMinimumStockLevel();
  }
}
