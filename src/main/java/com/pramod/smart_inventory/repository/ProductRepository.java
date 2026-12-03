package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.Product;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

  // Find product using SKU
  Optional<Product> findBySku(String sku);

  // Check whether SKU already exists
  boolean existsBySku(String sku);

  // Check duplicate SKU excluding current product
  boolean existsBySkuAndIdNot(String sku, Long id);

  // Lock product row during stock updates
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT p FROM Product p WHERE p.id = :id")
  Optional<Product> findByIdForUpdate(@Param("id") Long id);

  // Find all active products with low stock
  @Query(
      """
           SELECT p
           FROM Product p
           WHERE p.active = true
           AND p.quantity <= p.minimumStockLevel
           ORDER BY p.quantity ASC
           """)
  List<Product> findLowStockProducts();

  // Count active products with low stock
  @Query(
      """
           SELECT COUNT(p)
           FROM Product p
           WHERE p.active = true
           AND p.quantity <= p.minimumStockLevel
           """)
  long countLowStockProducts();
}
