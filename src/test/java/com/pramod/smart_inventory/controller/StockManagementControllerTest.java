package com.pramod.smart_inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pramod.smart_inventory.dto.StockMovementRequest;
import com.pramod.smart_inventory.dto.StockMovementResponse;
import com.pramod.smart_inventory.entity.MovementType;
import com.pramod.smart_inventory.service.StockManagementService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(StockManagementController.class)
class StockManagementControllerTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private StockManagementService stockManagementService;

  @Test
  void shouldProcessStockInSuccessfully() throws Exception {

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.STOCK_IN, 20, "Supplier delivery");

    StockMovementResponse response =
        new StockMovementResponse(
            1L,
            1L,
            "Laptop",
            "LAP-001",
            MovementType.STOCK_IN,
            20,
            50,
            70,
            "Supplier delivery",
            LocalDateTime.now());

    when(stockManagementService.processStockMovement(any())).thenReturn(response);

    mockMvc
        .perform(
            post("/api/v1/stock/movements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.productId").value(1))
        .andExpect(jsonPath("$.movementType").value("STOCK_IN"))
        .andExpect(jsonPath("$.previousQuantity").value(50))
        .andExpect(jsonPath("$.newQuantity").value(70));
  }

  @Test
  void shouldProcessStockOutSuccessfully() throws Exception {

    StockMovementRequest request =
        new StockMovementRequest(1L, MovementType.STOCK_OUT, 10, "Customer order");

    StockMovementResponse response =
        new StockMovementResponse(
            2L,
            1L,
            "Laptop",
            "LAP-001",
            MovementType.STOCK_OUT,
            10,
            50,
            40,
            "Customer order",
            LocalDateTime.now());

    when(stockManagementService.processStockMovement(any())).thenReturn(response);

    mockMvc
        .perform(
            post("/api/v1/stock/movements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.movementType").value("STOCK_OUT"))
        .andExpect(jsonPath("$.newQuantity").value(40));
  }

  @Test
  void shouldRejectInvalidProductId() throws Exception {

    String request =
        """
                {
                    "productId": 0,
                    "movementType": "STOCK_IN",
                    "quantity": 10,
                    "note": "Invalid product"
                }
                """;

    mockMvc
        .perform(
            post("/api/v1/stock/movements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
        .andExpect(status().isBadRequest());
  }

  @Test
  void shouldRejectNegativeQuantity() throws Exception {

    String request =
        """
                {
                    "productId": 1,
                    "movementType": "STOCK_IN",
                    "quantity": -10,
                    "note": "Invalid quantity"
                }
                """;

    mockMvc
        .perform(
            post("/api/v1/stock/movements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
        .andExpect(status().isBadRequest());
  }

  @Test
  void shouldRejectMissingMovementType() throws Exception {

    String request =
        """
                {
                    "productId": 1,
                    "quantity": 10,
                    "note": "Missing movement type"
                }
                """;

    mockMvc
        .perform(
            post("/api/v1/stock/movements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
        .andExpect(status().isBadRequest());
  }
}
