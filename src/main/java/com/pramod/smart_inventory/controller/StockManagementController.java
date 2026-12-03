package com.pramod.smart_inventory.controller;

import com.pramod.smart_inventory.dto.StockMovementRequest;
import com.pramod.smart_inventory.dto.StockMovementResponse;
import com.pramod.smart_inventory.service.StockManagementService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/stock")
public class StockManagementController {

  private final StockManagementService stockManagementService;

  public StockManagementController(StockManagementService stockManagementService) {
    this.stockManagementService = stockManagementService;
  }

  @PostMapping("/movements")
  @ResponseStatus(HttpStatus.CREATED)
  public StockMovementResponse processStockMovement(
      @Valid @RequestBody StockMovementRequest request) {

    return stockManagementService.processStockMovement(request);
  }

  @GetMapping("/products/{productId}/history")
  public Page<StockMovementResponse> getProductStockHistory(
      @PathVariable Long productId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {

    validatePagination(page, size);

    Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

    return stockManagementService.getProductStockHistory(productId, pageable);
  }

  @GetMapping("/products/{productId}/history/all")
  public List<StockMovementResponse> getAllProductStockHistory(@PathVariable Long productId) {

    return stockManagementService.getProductStockHistory(productId);
  }

  private void validatePagination(int page, int size) {

    if (page < 0 || size < 1 || size > 100) {
      throw new IllegalArgumentException(
          "Page must be non-negative and size must be between 1 and 100");
    }
  }
}
