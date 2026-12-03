package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.PurchaseOrder;
import com.pramod.smart_inventory.entity.PurchaseOrderStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

  // Find purchase order by order number
  Optional<PurchaseOrder> findByOrderNumber(String orderNumber);

  // Check whether an order number already exists
  boolean existsByOrderNumber(String orderNumber);

  // Find purchase orders by status
  Page<PurchaseOrder> findByStatus(PurchaseOrderStatus status, Pageable pageable);

  // Find purchase orders by supplier
  Page<PurchaseOrder> findBySupplierId(Long supplierId, Pageable pageable);

  // Find purchase orders by supplier and status
  Page<PurchaseOrder> findBySupplierIdAndStatus(
      Long supplierId, PurchaseOrderStatus status, Pageable pageable);

  // Lock purchase order during transactional operations
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
            SELECT purchaseOrder
            FROM PurchaseOrder purchaseOrder
            WHERE purchaseOrder.id = :orderId
            """)
  Optional<PurchaseOrder> findByIdForUpdate(@Param("orderId") Long orderId);
}
