package com.pramod.smart_inventory.dto;

import java.math.BigDecimal;

public record SalesOrderItemResponse(
    Long id,
    Long productId,
    String productName,
    String sku,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal lineTotal) {}
