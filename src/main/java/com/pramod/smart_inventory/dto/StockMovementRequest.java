package com.pramod.smart_inventory.dto;

import com.pramod.smart_inventory.entity.MovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record StockMovementRequest(
    @NotNull(message = "Product ID is required") @Positive(message = "Product ID must be positive")
        Long productId,
    @NotNull(message = "Movement type is required") MovementType movementType,
    @NotNull(message = "Quantity is required")
        @PositiveOrZero(message = "Quantity cannot be negative")
        Integer quantity,
    @Size(max = 500, message = "Note cannot exceed 500 characters") String note) {}
