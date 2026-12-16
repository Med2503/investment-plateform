package org.bank.customerservice.integration;

import org.bank.customerservice.dto.request.CreateCustomerRequest;
import org.bank.customerservice.entity.Customer;
import org.bank.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
class CustomerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void setUp() {
        customerRepository.deleteAll();
    }

    @Test
    @DisplayName("Full CRUD flow - create, get, update, search, delete")
    void fullCrudFlow() throws Exception {
        CreateCustomerRequest createRequest = CreateCustomerRequest.builder()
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

        // Create
        mockMvc.perform(post("/api/v1/customers")
                        .header("X-User-Id", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(100))
                .andExpect(jsonPath("$.firstName").value("John"));

        assertThat(customerRepository.existsByUserId(100L)).isTrue();

        // Get
        mockMvc.perform(get("/api/v1/customers/me")
                        .header("X-User-Id", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("John"));

        // Update
        CreateCustomerRequest updateRequest = CreateCustomerRequest.builder()
                .firstName("Jane")
                .lastName("Smith")
                .email("jane.smith@example.com")
                .phoneNumber("+33987654321")
                .dateOfBirth(LocalDate.of(1995, 5, 10))
                .nationality("French")
                .address("456 New St")
                .city("Lyon")
                .country("France")
                .build();

        mockMvc.perform(put("/api/v1/customers/me")
                        .header("X-User-Id", "100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"));

        // Search
        mockMvc.perform(get("/api/v1/customers/search")
                        .param("key", "Jane"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Delete
        mockMvc.perform(delete("/api/v1/customers/me")
                        .header("X-User-Id", "100"))
                .andExpect(status().isOk());

        assertThat(customerRepository.existsByUserId(100L)).isFalse();
    }
}
