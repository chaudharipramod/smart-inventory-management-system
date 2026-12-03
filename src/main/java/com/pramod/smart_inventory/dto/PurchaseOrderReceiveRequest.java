package com.pramod.smart_inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PurchaseOrderReceiveRequest(
    @NotEmpty(message = "At least one item must be received")
        @Size(max = 100, message = "Cannot receive more than 100 items at once")
        List<@Valid PurchaseOrderReceiveItemRequest> items) {}
