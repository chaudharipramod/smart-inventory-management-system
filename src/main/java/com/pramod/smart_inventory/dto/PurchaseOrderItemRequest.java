package com.pramod.smart_inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record PurchaseOrderItemRequest(
    @NotNull(message = "Product ID is required") @Positive(message = "Product ID must be positive")
        Long productId,
    @NotNull(message = "Ordered quantity is required")
        @Positive(message = "Ordered quantity must be greater than zero")
        Integer quantityOrdered,
    @NotNull(message = "Unit cost is required")
        @DecimalMin(value = "0.01", message = "Unit cost must be greater than zero")
        BigDecimal unitCost) {}
