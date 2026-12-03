package com.pramod.smart_inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pramod.smart_inventory.dto.SalesOrderItemResponse;
import com.pramod.smart_inventory.dto.SalesOrderRequest;
import com.pramod.smart_inventory.dto.SalesOrderResponse;
import com.pramod.smart_inventory.entity.SalesOrderStatus;
import com.pramod.smart_inventory.service.SalesOrderService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(SalesOrderController.class)
class SalesOrderControllerTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private SalesOrderService salesOrderService;

  // CREATE SALES ORDER

  @Test
  void createSalesOrder_shouldReturnCreated() throws Exception {

    SalesOrderRequest request =
        new SalesOrderRequest(
            1L,
            List.of(new com.pramod.smart_inventory.dto.SalesOrderItemRequest(1L, 2)),
            "Test order");

    SalesOrderResponse response = createResponse();

    when(salesOrderService.createSalesOrder(any(SalesOrderRequest.class))).thenReturn(response);

    mockMvc
        .perform(
            post("/api/v1/sales-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.orderNumber").value("SO-TEST000000001"))
        .andExpect(jsonPath("$.status").value("DRAFT"))
        .andExpect(jsonPath("$.totalAmount").value(100000.00));

    verify(salesOrderService).createSalesOrder(any(SalesOrderRequest.class));
  }

  // GET SALES ORDER BY ID

  @Test
  void getSalesOrderById_shouldReturnOrder() throws Exception {

    when(salesOrderService.getSalesOrderById(1L)).thenReturn(createResponse());

    mockMvc
        .perform(get("/api/v1/sales-orders/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.customerId").value(1))
        .andExpect(jsonPath("$.status").value("DRAFT"));

    verify(salesOrderService).getSalesOrderById(1L);
  }

  // GET ALL SALES ORDERS

  @Test
  void getAllSalesOrders_shouldReturnPagedOrders() throws Exception {

    Page<SalesOrderResponse> page =
        new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);

    when(salesOrderService.getAllSalesOrders(any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/sales-orders").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(1))
        .andExpect(jsonPath("$.content[0].status").value("DRAFT"))
        .andExpect(jsonPath("$.page.totalElements").value(1));
  }

  // GET ORDERS BY CUSTOMER

  @Test
  void getOrdersByCustomer_shouldReturnCustomerOrders() throws Exception {

    Page<SalesOrderResponse> page =
        new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);

    when(salesOrderService.getOrdersByCustomer(eq(1L), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/sales-orders/customer/1").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].customerId").value(1))
        .andExpect(jsonPath("$.page.totalElements").value(1));

    verify(salesOrderService).getOrdersByCustomer(eq(1L), any());
  }

  // GET ORDERS BY STATUS

  @Test
  void getOrdersByStatus_shouldReturnMatchingOrders() throws Exception {

    Page<SalesOrderResponse> page =
        new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);

    when(salesOrderService.getOrdersByStatus(eq(SalesOrderStatus.DRAFT), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/sales-orders/status/DRAFT").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].status").value("DRAFT"));

    verify(salesOrderService).getOrdersByStatus(eq(SalesOrderStatus.DRAFT), any());
  }

  // CONFIRM SALES ORDER

  @Test
  void confirmSalesOrder_shouldReturnConfirmedOrder() throws Exception {

    SalesOrderResponse response = createResponseWithStatus(SalesOrderStatus.CONFIRMED);

    when(salesOrderService.confirmSalesOrder(1L)).thenReturn(response);

    mockMvc
        .perform(patch("/api/v1/sales-orders/1/confirm"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CONFIRMED"));

    verify(salesOrderService).confirmSalesOrder(1L);
  }

  // CANCEL SALES ORDER

  @Test
  void cancelSalesOrder_shouldReturnCancelledOrder() throws Exception {

    SalesOrderResponse response = createResponseWithStatus(SalesOrderStatus.CANCELLED);

    when(salesOrderService.cancelSalesOrder(1L)).thenReturn(response);

    mockMvc
        .perform(patch("/api/v1/sales-orders/1/cancel"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELLED"));

    verify(salesOrderService).cancelSalesOrder(1L);
  }

  // INVALID REQUEST

  @Test
  void createSalesOrder_shouldReturnBadRequestForInvalidRequest() throws Exception {

    String invalidRequest =
        """
                {
                    "customerId": 1,
                    "items": [],
                    "notes": "Invalid order"
                }
                """;

    mockMvc
        .perform(
            post("/api/v1/sales-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
        .andExpect(status().isBadRequest());
  }

  // TEST RESPONSE HELPERS

  private SalesOrderResponse createResponse() {

    return createResponseWithStatus(SalesOrderStatus.DRAFT);
  }

  private SalesOrderResponse createResponseWithStatus(SalesOrderStatus status) {

    SalesOrderItemResponse item =
        new SalesOrderItemResponse(
            1L,
            1L,
            "Laptop",
            "LAP-001",
            2,
            new BigDecimal("50000.00"),
            new BigDecimal("100000.00"));

    return new SalesOrderResponse(
        1L,
        "SO-TEST000000001",
        1L,
        "Test Customer",
        "customer@example.com",
        status,
        new BigDecimal("100000.00"),
        "Test order",
        List.of(item),
        LocalDateTime.of(2026, 12, 3, 10, 0),
        LocalDateTime.of(2026, 12, 3, 10, 0));
  }
}
