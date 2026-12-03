package com.pramod.smart_inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(
    Long id,
    String sku,
    String name,
    String description,
    BigDecimal price,
    Integer quantity,
    Integer minimumStockLevel,
    Boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
