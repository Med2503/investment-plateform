package org.bank.customerservice.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/customers/me");
    }

    @Test
    @DisplayName("handleCustomerNotFound - should return 404 ApiError")
    void handleCustomerNotFound_shouldReturn404() {
        CustomerNotFoundException ex = new CustomerNotFoundException("Customer not found");

        ResponseEntity<ApiError> response = handler.handleCustomerNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getStatus()).isEqualTo(404);
        assertThat(body.getError()).isEqualTo("Not Found");
        assertThat(body.getCode()).isEqualTo("CUSTOMER_NOT_FOUND");
        assertThat(body.getMessage()).isEqualTo("Customer not found");
        assertThat(body.getPath()).isEqualTo("/api/v1/customers/me");
        assertThat(body.getTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("handleCustomerAlreadyExists - should return 409 ApiError")
    void handleCustomerAlreadyExists_shouldReturn409() {
        CustomerAlreadyExistException ex = new CustomerAlreadyExistException("Customer exists");

        ResponseEntity<ApiError> response = handler.handleCustomerAlreadyExists(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getStatus()).isEqualTo(409);
        assertThat(body.getError()).isEqualTo("Conflict");
        assertThat(body.getCode()).isEqualTo("CUSTOMER_ALREADY_EXISTS");
        assertThat(body.getMessage()).isEqualTo("Customer exists");
        assertThat(body.getPath()).isEqualTo("/api/v1/customers/me");
    }

    @Test
    @DisplayName("handleGenericException - should return 500 ApiError")
    void handleGenericException_shouldReturn500() {
        Exception ex = new RuntimeException("Unexpected error");

        ResponseEntity<ApiError> response = handler.handleGenericException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getStatus()).isEqualTo(500);
        assertThat(body.getError()).isEqualTo("Internal Server Error");
        assertThat(body.getCode()).isEqualTo("INTERNAL_SERVER_ERROR");
        assertThat(body.getMessage()).isEqualTo("Unexpected error");
        assertThat(body.getPath()).isEqualTo("/api/v1/customers/me");
    }
}
