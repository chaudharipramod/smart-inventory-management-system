package com.pramod.smart_inventory.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductRequest(
    @NotBlank(message = "SKU is required")
        @Size(max = 50, message = "SKU cannot exceed 50 characters")
        String sku,
    @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Product name cannot exceed 150 characters")
        String name,
    @Size(max = 1000, message = "Description cannot exceed 1000 characters") String description,
    @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        @Digits(integer = 10, fraction = 2, message = "Price supports up to 2 decimal places")
        BigDecimal price,
    @NotNull(message = "Quantity is required")
        @PositiveOrZero(message = "Quantity cannot be negative")
        Integer quantity,
    @NotNull(message = "Minimum stock level is required")
        @PositiveOrZero(message = "Minimum stock level cannot be negative")
        Integer minimumStockLevel,
    Boolean active) {}
