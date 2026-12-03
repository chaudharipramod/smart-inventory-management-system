package com.pramod.smart_inventory.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pramod.smart_inventory.entity.Product;
import com.pramod.smart_inventory.service.LowStockService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LowStockController.class)
class LowStockControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private LowStockService lowStockService;

  private Product createProduct() {
    Product product = new Product();
    product.setId(1L);
    product.setSku("TEST-001");
    product.setName("Test Product");
    product.setQuantity(5);
    product.setMinimumStockLevel(10);
    product.setActive(true);
    return product;
  }

  @Test
  void getLowStockProductsShouldReturnProducts() throws Exception {
    when(lowStockService.getLowStockProducts()).thenReturn(List.of(createProduct()));

    mockMvc
        .perform(get("/api/v1/stock/low-stock"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].name").value("Test Product"))
        .andExpect(jsonPath("$[0].quantity").value(5))
        .andExpect(jsonPath("$[0].minimumStockLevel").value(10));

    verify(lowStockService).getLowStockProducts();
  }

  @Test
  void getLowStockProductsShouldReturnEmptyArray() throws Exception {
    when(lowStockService.getLowStockProducts()).thenReturn(List.of());

    mockMvc
        .perform(get("/api/v1/stock/low-stock"))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));
  }

  @Test
  void getLowStockCountShouldReturnCount() throws Exception {
    when(lowStockService.getLowStockCount()).thenReturn(5L);

    mockMvc
        .perform(get("/api/v1/stock/low-stock/count"))
        .andExpect(status().isOk())
        .andExpect(content().string("5"));

    verify(lowStockService).getLowStockCount();
  }

  @Test
  void getProductStockStatusShouldReturnProduct() throws Exception {
    when(lowStockService.getProductStockStatus(1L)).thenReturn(createProduct());

    mockMvc
        .perform(get("/api/v1/stock/products/{productId}/stock-status", 1L))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.sku").value("TEST-001"))
        .andExpect(jsonPath("$.quantity").value(5))
        .andExpect(jsonPath("$.active").value(true));

    verify(lowStockService).getProductStockStatus(1L);
  }

  @Test
  void getProductStockStatusShouldHandleMissingProduct() throws Exception {

    when(lowStockService.getProductStockStatus(99L))
        .thenThrow(new jakarta.persistence.EntityNotFoundException("Product not found: 99"));

    mockMvc
        .perform(get("/api/v1/stock/products/{productId}/stock-status", 99L))
        .andExpect(status().isNotFound());
  }
}
