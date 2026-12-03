package com.pramod.smart_inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SalesOrderRequest(
    @NotNull(message = "Customer ID is required.")
        @Positive(message = "Customer ID must be positive.")
        Long customerId,
    @NotEmpty(message = "An order must contain at least one item.")
        @Size(max = 100, message = "An order cannot contain more than 100 items.")
        List<@Valid SalesOrderItemRequest> items,
    @Size(max = 500, message = "Notes cannot exceed 500 characters.") String notes) {}
