package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.SalesOrder;
import com.pramod.smart_inventory.entity.SalesOrderStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

  Optional<SalesOrder> findByOrderNumber(String orderNumber);

  boolean existsByOrderNumber(String orderNumber);

  Page<SalesOrder> findByCustomerId(Long customerId, Pageable pageable);

  Page<SalesOrder> findByStatus(SalesOrderStatus status, Pageable pageable);

  Page<SalesOrder> findByCustomerIdAndStatus(
      Long customerId, SalesOrderStatus status, Pageable pageable);

  Page<SalesOrder> findByOrderNumberContainingIgnoreCase(String orderNumber, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
        SELECT so
        FROM SalesOrder so
        WHERE so.id = :id
    """)
  Optional<SalesOrder> findByIdForUpdate(@Param("id") Long id);
}
