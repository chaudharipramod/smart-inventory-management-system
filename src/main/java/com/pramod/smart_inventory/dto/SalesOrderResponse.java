package com.pramod.smart_inventory.dto;

import com.pramod.smart_inventory.entity.SalesOrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SalesOrderResponse(
    Long id,
    String orderNumber,
    Long customerId,
    String customerName,
    String customerEmail,
    SalesOrderStatus status,
    BigDecimal totalAmount,
    String notes,
    List<SalesOrderItemResponse> items,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
