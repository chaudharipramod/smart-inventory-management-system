package com.pramod.smart_inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PurchaseOrderReceiveItemRequest(
    @NotNull(message = "Purchase order item ID is required")
        @Positive(message = "Purchase order item ID must be positive")
        Long itemId,
    @NotNull(message = "Received quantity is required")
        @Positive(message = "Received quantity must be greater than zero")
        Integer quantityReceived) {}
