package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.SalesOrderItem;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalesOrderItemRepository extends JpaRepository<SalesOrderItem, Long> {

  List<SalesOrderItem> findBySalesOrderId(Long salesOrderId);

  List<SalesOrderItem> findByProductId(Long productId);

  boolean existsBySalesOrderIdAndProductId(Long salesOrderId, Long productId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
        SELECT item
        FROM SalesOrderItem item
        WHERE item.id = :id
    """)
  Optional<SalesOrderItem> findByIdForUpdate(@Param("id") Long id);
}
