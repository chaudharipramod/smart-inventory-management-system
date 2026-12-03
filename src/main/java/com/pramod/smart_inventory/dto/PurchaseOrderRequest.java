package com.pramod.smart_inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderRequest(
    @NotNull(message = "Supplier ID is required")
        @Positive(message = "Supplier ID must be positive")
        Long supplierId,
    LocalDate expectedDeliveryDate,
    @Size(max = 1000, message = "Notes cannot exceed 1000 characters") String notes,
    @NotEmpty(message = "Purchase order must contain at least one item")
        List<@Valid PurchaseOrderItemRequest> items) {}
