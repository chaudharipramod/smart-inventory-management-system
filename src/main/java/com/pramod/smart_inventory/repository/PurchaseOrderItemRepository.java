package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.PurchaseOrderItem;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, Long> {

  List<PurchaseOrderItem> findByPurchaseOrderId(Long purchaseOrderId);

  List<PurchaseOrderItem> findByProductId(Long productId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
            SELECT item
            FROM PurchaseOrderItem item
            WHERE item.id = :itemId
            """)
  Optional<PurchaseOrderItem> findByIdForUpdate(@Param("itemId") Long itemId);
}
