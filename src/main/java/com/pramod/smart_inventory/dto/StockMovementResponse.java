package com.pramod.smart_inventory.dto;

import com.pramod.smart_inventory.entity.MovementType;
import java.time.LocalDateTime;

public record StockMovementResponse(
    Long id,
    Long productId,
    String productName,
    String sku,
    MovementType movementType,
    Integer quantity,
    Integer previousQuantity,
    Integer newQuantity,
    String note,
    LocalDateTime createdAt) {}
