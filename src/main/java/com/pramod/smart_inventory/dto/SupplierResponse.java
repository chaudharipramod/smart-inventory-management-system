package com.pramod.smart_inventory.dto;

import java.time.LocalDateTime;

public record SupplierResponse(
    Long id,
    String name,
    String contactPerson,
    String email,
    String phone,
    String address,
    Boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
