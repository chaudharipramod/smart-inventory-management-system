package com.pramod.smart_inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pramod.smart_inventory.dto.CustomerRequest;
import com.pramod.smart_inventory.dto.CustomerResponse;
import com.pramod.smart_inventory.service.CustomerService;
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

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private CustomerService customerService;

  private CustomerRequest createRequest() {
    return new CustomerRequest(
        "Pramod Chaudhari", "pramod@example.com", "9876543210", "Aurangabad, Maharashtra");
  }

  private CustomerResponse createResponse() {
    return new CustomerResponse(
        1L,
        "Pramod Chaudhari",
        "pramod@example.com",
        "9876543210",
        "Aurangabad, Maharashtra",
        true,
        null,
        null);
  }

  @Test
  void createCustomer_shouldReturnCreated() throws Exception {
    when(customerService.createCustomer(any(CustomerRequest.class))).thenReturn(createResponse());

    mockMvc
        .perform(
            post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Pramod Chaudhari"))
        .andExpect(jsonPath("$.email").value("pramod@example.com"));

    verify(customerService).createCustomer(any(CustomerRequest.class));
  }

  @Test
  void getCustomerById_shouldReturnCustomer() throws Exception {
    when(customerService.getCustomerById(1L)).thenReturn(createResponse());

    mockMvc
        .perform(get("/api/v1/customers/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Pramod Chaudhari"));

    verify(customerService).getCustomerById(1L);
  }

  @Test
  void getAllCustomers_shouldReturnPagedCustomers() throws Exception {
    Page<CustomerResponse> page =
        new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);

    when(customerService.getAllCustomers(any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/customers").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].name").value("Pramod Chaudhari"))
        .andExpect(jsonPath("$.page.totalElements").value(1));
  }

  @Test
  void getCustomersByStatus_shouldReturnFilteredCustomers() throws Exception {
    Page<CustomerResponse> page =
        new PageImpl<>(List.of(createResponse()), PageRequest.of(0, 10), 1);

    when(customerService.getCustomersByStatus(eq(true), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/customers/status/true"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].active").value(true));
  }

  @Test
  void searchCustomers_shouldReturnMatchingCustomers() throws Exception {
    when(customerService.searchCustomers("Pramod")).thenReturn(List.of(createResponse()));

    mockMvc
        .perform(get("/api/v1/customers/search").param("name", "Pramod"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("Pramod Chaudhari"));
  }

  @Test
  void getActiveCustomers_shouldReturnActiveCustomers() throws Exception {
    when(customerService.getActiveCustomers()).thenReturn(List.of(createResponse()));

    mockMvc
        .perform(get("/api/v1/customers/active"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].active").value(true));
  }

  @Test
  void updateCustomer_shouldReturnUpdatedCustomer() throws Exception {
    CustomerRequest updateRequest =
        new CustomerRequest(
            "Updated Customer", "updated@example.com", "9123456780", "Pune, Maharashtra");

    CustomerResponse updatedResponse =
        new CustomerResponse(
            1L,
            "Updated Customer",
            "updated@example.com",
            "9123456780",
            "Pune, Maharashtra",
            true,
            null,
            null);

    when(customerService.updateCustomer(eq(1L), any(CustomerRequest.class)))
        .thenReturn(updatedResponse);

    mockMvc
        .perform(
            put("/api/v1/customers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Updated Customer"))
        .andExpect(jsonPath("$.email").value("updated@example.com"));
  }

  @Test
  void updateCustomerStatus_shouldReturnUpdatedStatus() throws Exception {
    CustomerResponse inactiveResponse =
        new CustomerResponse(
            1L,
            "Pramod Chaudhari",
            "pramod@example.com",
            "9876543210",
            "Aurangabad, Maharashtra",
            false,
            null,
            null);

    when(customerService.updateCustomerStatus(1L, false)).thenReturn(inactiveResponse);

    mockMvc
        .perform(patch("/api/v1/customers/1/status").param("active", "false"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.active").value(false));
  }

  @Test
  void deleteCustomer_shouldReturnNoContent() throws Exception {
    doNothing().when(customerService).deleteCustomer(1L);

    mockMvc.perform(delete("/api/v1/customers/1")).andExpect(status().isNoContent());

    verify(customerService).deleteCustomer(1L);
  }

  @Test
  void createCustomer_shouldRejectInvalidRequest() throws Exception {
    CustomerRequest invalidRequest =
        new CustomerRequest("", "invalid-email", "9876543210", "Aurangabad");

    mockMvc
        .perform(
            post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verify(customerService, never()).createCustomer(any(CustomerRequest.class));
  }
}
