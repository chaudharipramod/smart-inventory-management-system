package com.pramod.smart_inventory.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pramod.smart_inventory.dto.PurchaseOrderItemRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderReceiveItemRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderReceiveRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderRequest;
import com.pramod.smart_inventory.dto.PurchaseOrderResponse;
import com.pramod.smart_inventory.entity.PurchaseOrderStatus;
import com.pramod.smart_inventory.exception.GlobalExceptionHandler;
import com.pramod.smart_inventory.service.PurchaseOrderService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(PurchaseOrderController.class)
@Import(GlobalExceptionHandler.class)
class PurchaseOrderControllerTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private PurchaseOrderService purchaseOrderService;

  // ---------------------------------------------------------
  // TEST DATA
  // ---------------------------------------------------------

  private PurchaseOrderRequest createRequest() {

    return new PurchaseOrderRequest(
        1L,
        LocalDate.now().plusDays(7),
        "December inventory",
        List.of(new PurchaseOrderItemRequest(1L, 100, new BigDecimal("50.00"))));
  }

  private PurchaseOrderReceiveRequest createReceiveRequest() {

    return new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveItemRequest(1L, 40)));
  }

  private PurchaseOrderResponse createResponse() {

    return new PurchaseOrderResponse(
        1L,
        "PO-20261203-TEST1234",
        1L,
        "ABC Suppliers",
        PurchaseOrderStatus.ORDERED,
        LocalDate.now(),
        LocalDate.now().plusDays(7),
        new BigDecimal("5000.00"),
        "December inventory",
        List.of(),
        null,
        null);
  }

  private Page<PurchaseOrderResponse> createPage() {

    return new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);
  }

  // ---------------------------------------------------------
  // CREATE PURCHASE ORDER
  // ---------------------------------------------------------

  @Test
  void createPurchaseOrderSuccessfully() throws Exception {

    when(purchaseOrderService.createPurchaseOrder(any())).thenReturn(createResponse());

    mockMvc
        .perform(
            post("/api/v1/purchase-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.orderNumber").value("PO-20261203-TEST1234"))
        .andExpect(jsonPath("$.supplierName").value("ABC Suppliers"))
        .andExpect(jsonPath("$.status").value("ORDERED"));

    verify(purchaseOrderService).createPurchaseOrder(any());
  }

  @Test
  void createPurchaseOrderWithInvalidRequestReturnsBadRequest() throws Exception {

    PurchaseOrderRequest invalidRequest =
        new PurchaseOrderRequest(null, LocalDate.now().plusDays(7), "Invalid order", List.of());

    mockMvc
        .perform(
            post("/api/v1/purchase-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(purchaseOrderService);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDER BY ID
  // ---------------------------------------------------------

  @Test
  void getPurchaseOrderByIdSuccessfully() throws Exception {

    when(purchaseOrderService.getPurchaseOrderById(1L)).thenReturn(createResponse());

    mockMvc
        .perform(get("/api/v1/purchase-orders/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.supplierName").value("ABC Suppliers"));

    verify(purchaseOrderService).getPurchaseOrderById(1L);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDER BY ORDER NUMBER
  // ---------------------------------------------------------

  @Test
  void getPurchaseOrderByOrderNumberSuccessfully() throws Exception {

    when(purchaseOrderService.getPurchaseOrderByOrderNumber("PO-20261203-TEST1234"))
        .thenReturn(createResponse());

    mockMvc
        .perform(get("/api/v1/purchase-orders/number/PO-20261203-TEST1234"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderNumber").value("PO-20261203-TEST1234"));

    verify(purchaseOrderService).getPurchaseOrderByOrderNumber("PO-20261203-TEST1234");
  }

  // ---------------------------------------------------------
  // GET ALL PURCHASE ORDERS
  // ---------------------------------------------------------

  @Test
  void getAllPurchaseOrdersSuccessfully() throws Exception {

    when(purchaseOrderService.getAllPurchaseOrders(any(Pageable.class))).thenReturn(createPage());

    mockMvc
        .perform(get("/api/v1/purchase-orders").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.content[0].id").value(1))
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.page.totalPages").value(1))
        .andExpect(jsonPath("$.page.size").value(10))
        .andExpect(jsonPath("$.page.number").value(0));

    verify(purchaseOrderService).getAllPurchaseOrders(any(Pageable.class));
  }

  @Test
  void getAllPurchaseOrdersWithDefaultPaginationSuccessfully() throws Exception {

    when(purchaseOrderService.getAllPurchaseOrders(any(Pageable.class))).thenReturn(createPage());

    mockMvc
        .perform(get("/api/v1/purchase-orders"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.page.totalPages").value(1))
        .andExpect(jsonPath("$.page.size").value(10))
        .andExpect(jsonPath("$.page.number").value(0));

    verify(purchaseOrderService).getAllPurchaseOrders(any(Pageable.class));
  }

  @Test
  void getAllPurchaseOrdersWithInvalidPageReturnsBadRequest() throws Exception {

    mockMvc
        .perform(get("/api/v1/purchase-orders").param("page", "-1"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(purchaseOrderService);
  }

  @Test
  void getAllPurchaseOrdersWithInvalidSizeReturnsBadRequest() throws Exception {

    mockMvc
        .perform(get("/api/v1/purchase-orders").param("size", "101"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(purchaseOrderService);
  }

  @Test
  void getAllPurchaseOrdersWithZeroSizeReturnsBadRequest() throws Exception {

    mockMvc
        .perform(get("/api/v1/purchase-orders").param("size", "0"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(purchaseOrderService);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY STATUS
  // ---------------------------------------------------------

  @Test
  void getPurchaseOrdersByStatusSuccessfully() throws Exception {

    when(purchaseOrderService.getPurchaseOrdersByStatus(
            eq(PurchaseOrderStatus.ORDERED), any(Pageable.class)))
        .thenReturn(createPage());

    mockMvc
        .perform(
            get("/api/v1/purchase-orders/status/ORDERED").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].status").value("ORDERED"));

    verify(purchaseOrderService)
        .getPurchaseOrdersByStatus(eq(PurchaseOrderStatus.ORDERED), any(Pageable.class));
  }

  @Test
  void getPurchaseOrdersByInvalidStatusReturnsBadRequest() throws Exception {

    mockMvc
        .perform(get("/api/v1/purchase-orders/status/INVALID_STATUS"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(purchaseOrderService);
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY SUPPLIER
  // ---------------------------------------------------------

  @Test
  void getPurchaseOrdersBySupplierSuccessfully() throws Exception {

    when(purchaseOrderService.getPurchaseOrdersBySupplier(eq(1L), any(Pageable.class)))
        .thenReturn(createPage());

    mockMvc
        .perform(get("/api/v1/purchase-orders/supplier/1").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].supplierId").value(1));

    verify(purchaseOrderService).getPurchaseOrdersBySupplier(eq(1L), any(Pageable.class));
  }

  // ---------------------------------------------------------
  // GET PURCHASE ORDERS BY SUPPLIER AND STATUS
  // ---------------------------------------------------------

  @Test
  void getPurchaseOrdersBySupplierAndStatusSuccessfully() throws Exception {

    when(purchaseOrderService.getPurchaseOrdersBySupplierAndStatus(
            eq(1L), eq(PurchaseOrderStatus.ORDERED), any(Pageable.class)))
        .thenReturn(createPage());

    mockMvc
        .perform(
            get("/api/v1/purchase-orders/supplier/1/status/ORDERED")
                .param("page", "0")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].status").value("ORDERED"));

    verify(purchaseOrderService)
        .getPurchaseOrdersBySupplierAndStatus(
            eq(1L), eq(PurchaseOrderStatus.ORDERED), any(Pageable.class));
  }

  // ---------------------------------------------------------
  // UPDATE PURCHASE ORDER STATUS
  // ---------------------------------------------------------

  @Test
  void updatePurchaseOrderStatusSuccessfully() throws Exception {

    when(purchaseOrderService.updatePurchaseOrderStatus(1L, PurchaseOrderStatus.ORDERED))
        .thenReturn(createResponse());

    mockMvc
        .perform(patch("/api/v1/purchase-orders/1/status").param("status", "ORDERED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.status").value("ORDERED"));

    verify(purchaseOrderService).updatePurchaseOrderStatus(1L, PurchaseOrderStatus.ORDERED);
  }

  @Test
  void updatePurchaseOrderStatusWithInvalidStatusReturnsBadRequest() throws Exception {

    mockMvc
        .perform(patch("/api/v1/purchase-orders/1/status").param("status", "INVALID_STATUS"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(purchaseOrderService);
  }

  // ---------------------------------------------------------
  // RECEIVE PURCHASE ORDER ITEMS
  // ---------------------------------------------------------

  @Test
  void receivePurchaseOrderItemsSuccessfully() throws Exception {

    PurchaseOrderResponse partialResponse =
        new PurchaseOrderResponse(
            1L,
            "PO-20261203-TEST1234",
            1L,
            "ABC Suppliers",
            PurchaseOrderStatus.PARTIALLY_RECEIVED,
            LocalDate.now(),
            LocalDate.now().plusDays(7),
            new BigDecimal("5000.00"),
            "December inventory",
            List.of(),
            null,
            null);

    when(purchaseOrderService.receivePurchaseOrderItems(
            eq(1L), any(PurchaseOrderReceiveRequest.class)))
        .thenReturn(partialResponse);

    mockMvc
        .perform(
            post("/api/v1/purchase-orders/1/receive")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReceiveRequest())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.status").value("PARTIALLY_RECEIVED"));

    verify(purchaseOrderService)
        .receivePurchaseOrderItems(eq(1L), any(PurchaseOrderReceiveRequest.class));
  }

  @Test
  void receivePurchaseOrderItemsWithInvalidRequestReturnsBadRequest() throws Exception {

    PurchaseOrderReceiveRequest invalidRequest = new PurchaseOrderReceiveRequest(List.of());

    mockMvc
        .perform(
            post("/api/v1/purchase-orders/1/receive")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(purchaseOrderService);
  }
}
