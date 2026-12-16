package org.bank.customerservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.bank.customerservice.dto.request.CreateCustomerRequest;
import org.bank.customerservice.dto.response.CustomerResponse;
import org.bank.customerservice.exception.CustomerAlreadyExistException;
import org.bank.customerservice.exception.CustomerNotFoundException;
import org.bank.customerservice.service.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CustomerService customerService;

    private CreateCustomerRequest request;
    private CustomerResponse response;

    @BeforeEach
    void setUp() {
        request = CreateCustomerRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .phoneNumber("+33123456789")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .nationality("French")
                .address("123 Main St")
                .city("Paris")
                .country("France")
                .build();

        response = CustomerResponse.builder()
                .id(1L)
                .userId(100L)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .phoneNumber("+33123456789")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .nationality("French")
                .address("123 Main St")
                .city("Paris")
                .country("France")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/customers - should create customer and return 200")
    void createCustomer_shouldReturn200() throws Exception {
        when(customerService.createCustomer(eq(100L), any(CreateCustomerRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/customers")
                        .header("X-User-Id", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.userId").value(100))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.email").value("john.doe@example.com"));

        verify(customerService).createCustomer(eq(100L), any(CreateCustomerRequest.class));
    }

    @Test
    @DisplayName("POST /api/v1/customers - should return 400 when validation fails")
    void createCustomer_shouldReturn400WhenInvalid() throws Exception {
        CreateCustomerRequest invalidRequest = CreateCustomerRequest.builder()
                .firstName("")
                .lastName("")
                .email("invalid-email")
                .build();

        mockMvc.perform(post("/api/v1/customers")
                        .header("X-User-Id", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.validationsErrors.firstName").exists())
                .andExpect(jsonPath("$.validationsErrors.lastName").exists())
                .andExpect(jsonPath("$.validationsErrors.email").exists());

        verify(customerService, never()).createCustomer(any(), any());
    }

    @Test
    @DisplayName("POST /api/v1/customers - should return 409 when customer already exists")
    void createCustomer_shouldReturn409WhenExists() throws Exception {
        when(customerService.createCustomer(eq(100L), any(CreateCustomerRequest.class)))
                .thenThrow(new CustomerAlreadyExistException("Customer exits for this userId"));

        mockMvc.perform(post("/api/v1/customers")
                        .header("X-User-Id", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("CUSTOMER_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message").value("Customer exits for this userId"))
                .andExpect(jsonPath("$.path").value("/api/v1/customers"));
    }

    @Test
    @DisplayName("GET /api/v1/customers/me - should return current customer profile")
    void getMyProfile_shouldReturn200() throws Exception {
        when(customerService.getCurrentCustomerProfile(100L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/customers/me")
                        .header("X-User-Id", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.userId").value(100))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.email").value("john.doe@example.com"));

        verify(customerService).getCurrentCustomerProfile(100L);
    }

    @Test
    @DisplayName("GET /api/v1/customers/me - should return 404 when not found")
    void getMyProfile_shouldReturn404WhenNotFound() throws Exception {
        when(customerService.getCurrentCustomerProfile(100L))
                .thenThrow(new CustomerNotFoundException("Customer not found"));

        mockMvc.perform(get("/api/v1/customers/me")
                        .header("X-User-Id", "100"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Customer not found"))
                .andExpect(jsonPath("$.path").value("/api/v1/customers/me"));
    }

    @Test
    @DisplayName("PUT /api/v1/customers/me - should update customer profile")
    void updateMyProfile_shouldReturn200() throws Exception {
        when(customerService.updateCustomer(eq(100L), any(CreateCustomerRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/customers/me")
                        .header("X-User-Id", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("John"));

        verify(customerService).updateCustomer(eq(100L), any(CreateCustomerRequest.class));
    }

    @Test
    @DisplayName("PUT /api/v1/customers/me - should return 404 when customer not found")
    void updateMyProfile_shouldReturn404WhenNotFound() throws Exception {
        when(customerService.updateCustomer(eq(100L), any(CreateCustomerRequest.class)))
                .thenThrow(new CustomerNotFoundException("Customer not found"));

        mockMvc.perform(put("/api/v1/customers/me")
                        .header("X-User-Id", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    @DisplayName("DELETE /api/v1/customers/me - should delete customer profile")
    void deleteMyProfile_shouldReturn200() throws Exception {
        doNothing().when(customerService).deleteCustomer(100L);

        mockMvc.perform(delete("/api/v1/customers/me")
                        .header("X-User-Id", "100"))
                .andExpect(status().isOk());

        verify(customerService).deleteCustomer(100L);
    }

    @Test
    @DisplayName("DELETE /api/v1/customers/me - should return 404 when not found")
    void deleteMyProfile_shouldReturn404WhenNotFound() throws Exception {
        doThrow(new CustomerNotFoundException("Customer don't exits"))
                .when(customerService).deleteCustomer(100L);

        mockMvc.perform(delete("/api/v1/customers/me")
                        .header("X-User-Id", "100"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET /api/v1/customers/search - should return matching customers")
    void search_shouldReturnCustomers() throws Exception {
        when(customerService.searchCustomers("john")).thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/customers/search")
                        .param("key", "john"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("John"));

        verify(customerService).searchCustomers("john");
    }

    @Test
    @DisplayName("GET /api/v1/customers/search - should return empty list when no match")
    void search_shouldReturnEmptyList() throws Exception {
        when(customerService.searchCustomers("unknown")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/customers/search")
                        .param("key", "unknown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
