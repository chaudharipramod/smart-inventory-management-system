package com.pramod.smart_inventory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
    @NotBlank(message = "Supplier name is required")
        @Size(max = 150, message = "Supplier name cannot exceed 150 characters")
        String name,
    @Size(max = 100, message = "Contact person cannot exceed 100 characters") String contactPerson,
    @Email(message = "Please provide a valid email address")
        @Size(max = 150, message = "Email cannot exceed 150 characters")
        String email,
    @Pattern(regexp = "^[0-9+() .-]{7,20}$", message = "Please provide a valid phone number")
        String phone,
    @Size(max = 500, message = "Address cannot exceed 500 characters") String address) {}
