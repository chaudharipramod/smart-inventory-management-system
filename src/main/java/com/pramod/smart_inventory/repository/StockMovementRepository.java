package com.pramod.smart_inventory.repository;

import com.pramod.smart_inventory.entity.MovementType;
import com.pramod.smart_inventory.entity.StockMovement;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

  Page<StockMovement> findByProductId(Long productId, Pageable pageable);

  List<StockMovement> findByProductIdOrderByCreatedAtDesc(Long productId);

  List<StockMovement> findByMovementType(MovementType movementType);
}
