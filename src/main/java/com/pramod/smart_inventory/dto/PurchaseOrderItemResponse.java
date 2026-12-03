package com.pramod.smart_inventory.dto;

import java.math.BigDecimal;

public record PurchaseOrderItemResponse(
    Long id,
    Long productId,
    String productName,
    String sku,
    Integer quantityOrdered,
    Integer quantityReceived,
    Integer remainingQuantity,
    BigDecimal unitCost,
    BigDecimal lineTotal) {}
