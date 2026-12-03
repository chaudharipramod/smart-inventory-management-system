package com.pramod.smart_inventory.dto;

import com.pramod.smart_inventory.entity.PurchaseOrderStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PurchaseOrderResponse(
    Long id,
    String orderNumber,
    Long supplierId,
    String supplierName,
    PurchaseOrderStatus status,
    LocalDate orderDate,
    LocalDate expectedDeliveryDate,
    BigDecimal totalAmount,
    String notes,
    List<PurchaseOrderItemResponse> items,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
