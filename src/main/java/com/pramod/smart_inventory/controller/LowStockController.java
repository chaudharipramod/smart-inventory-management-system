package com.pramod.smart_inventory.controller;

import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.service.LowStockService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/stock")
public class LowStockController {

  private final LowStockService lowStockService;

  public LowStockController(LowStockService lowStockService) {
    this.lowStockService = lowStockService;
  }

  @GetMapping("/low-stock")
  public List<Product> getLowStockProducts() {
    return lowStockService.getLowStockProducts();
  }

  @GetMapping("/low-stock/count")
  public long getLowStockCount() {
    return lowStockService.getLowStockCount();
  }

  @GetMapping("/products/{productId}/stock-status")
  public Product getProductStockStatus(@PathVariable Long productId) {

    return lowStockService.getProductStockStatus(productId);
  }
}
