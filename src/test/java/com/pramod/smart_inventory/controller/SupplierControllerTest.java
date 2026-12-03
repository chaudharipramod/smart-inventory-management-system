package com.pramod.smart_inventory.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pramod.smart_inventory.dto.SupplierRequest;
import com.pramod.smart_inventory.dto.SupplierResponse;
import com.pramod.smart_inventory.exception.GlobalExceptionHandler;
import com.pramod.smart_inventory.service.SupplierService;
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

@WebMvcTest(SupplierController.class)
@Import(GlobalExceptionHandler.class)
class SupplierControllerTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private SupplierService supplierService;

  private SupplierRequest createRequest() {
    return new SupplierRequest("ABC Suppliers", "John", "abc@example.com", "9876543210", "Mumbai");
  }

  private SupplierResponse createResponse() {
    return new SupplierResponse(
        1L, "ABC Suppliers", "John", "abc@example.com", "9876543210", "Mumbai", true, null, null);
  }

  @Test
  void createSupplierSuccessfully() throws Exception {

    when(supplierService.createSupplier(any())).thenReturn(createResponse());

    mockMvc
        .perform(
            post("/api/v1/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("ABC Suppliers"));
  }

  @Test
  void createSupplierWithInvalidRequestReturnsBadRequest() throws Exception {

    SupplierRequest invalidRequest =
        new SupplierRequest("", "John", "invalid-email", "9876543210", "Mumbai");

    mockMvc
        .perform(
            post("/api/v1/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(supplierService);
  }

  @Test
  void getSupplierByIdSuccessfully() throws Exception {

    when(supplierService.getSupplierById(1L)).thenReturn(createResponse());

    mockMvc
        .perform(get("/api/v1/suppliers/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("ABC Suppliers"));
  }

  @Test
  void getAllSuppliersSuccessfully() throws Exception {

    Page<SupplierResponse> page =
        new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);

    when(supplierService.getAllSuppliers(any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/suppliers").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.content[0].name").value("ABC Suppliers"))
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.page.totalPages").value(1))
        .andExpect(jsonPath("$.page.size").value(10))
        .andExpect(jsonPath("$.page.number").value(0));

    verify(supplierService).getAllSuppliers(any());
  }

  @Test
  void getAllSuppliersWithInvalidPageReturnsBadRequest() throws Exception {

    mockMvc
        .perform(get("/api/v1/suppliers").param("page", "-1"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(supplierService);
  }

  @Test
  void getAllSuppliersWithInvalidSizeReturnsBadRequest() throws Exception {

    mockMvc
        .perform(get("/api/v1/suppliers").param("size", "101"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(supplierService);
  }

  @Test
  void getSuppliersByStatusSuccessfully() throws Exception {

    Page<SupplierResponse> page =
        new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);

    when(supplierService.getSuppliersByStatus(eq(true), any(Pageable.class))).thenReturn(page);

    mockMvc
        .perform(
            get("/api/v1/suppliers/status")
                .param("active", "true")
                .param("page", "0")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.content[0].name").value("ABC Suppliers"))
        .andExpect(jsonPath("$.content[0].active").value(true))
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.page.totalPages").value(1))
        .andExpect(jsonPath("$.page.size").value(10))
        .andExpect(jsonPath("$.page.number").value(0));

    verify(supplierService).getSuppliersByStatus(eq(true), any(Pageable.class));
  }

  @Test
  void getActiveSuppliersSuccessfully() throws Exception {

    when(supplierService.getActiveSuppliers()).thenReturn(List.of(createResponse()));

    mockMvc
        .perform(get("/api/v1/suppliers/active"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].active").value(true));
  }

  @Test
  void searchSuppliersSuccessfully() throws Exception {

    when(supplierService.searchSuppliers("ABC")).thenReturn(List.of(createResponse()));

    mockMvc
        .perform(get("/api/v1/suppliers/search").param("name", "ABC"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("ABC Suppliers"));
  }

  @Test
  void updateSupplierSuccessfully() throws Exception {

    when(supplierService.updateSupplier(eq(1L), any())).thenReturn(createResponse());

    mockMvc
        .perform(
            put("/api/v1/suppliers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1));
  }

  @Test
  void updateSupplierStatusSuccessfully() throws Exception {

    SupplierResponse inactiveResponse =
        new SupplierResponse(
            1L,
            "ABC Suppliers",
            "John",
            "abc@example.com",
            "9876543210",
            "Mumbai",
            false,
            null,
            null);

    when(supplierService.updateSupplierStatus(1L, false)).thenReturn(inactiveResponse);

    mockMvc
        .perform(patch("/api/v1/suppliers/1/status").param("active", "false"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.active").value(false));
  }

  @Test
  void deleteSupplierSuccessfully() throws Exception {

    doNothing().when(supplierService).deleteSupplier(1L);

    mockMvc.perform(delete("/api/v1/suppliers/1")).andExpect(status().isNoContent());

    verify(supplierService).deleteSupplier(1L);
  }
}
