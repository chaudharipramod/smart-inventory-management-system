package com.pramod.smart_inventory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
    @NotBlank(message = "Customer name is required")
        @Size(max = 150, message = "Name cannot exceed 150 characters")
        String name,
    @Email(message = "Enter a valid email address")
        @Size(max = 150, message = "Email cannot exceed 150 characters")
        String email,
    @Pattern(regexp = "^[+]?[0-9\\s()-]{7,20}$", message = "Enter a valid phone number")
        String phone,
    @Size(max = 500, message = "Address cannot exceed 500 characters") String address) {}
