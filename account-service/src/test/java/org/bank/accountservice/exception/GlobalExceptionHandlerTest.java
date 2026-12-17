package org.bank.accountservice.exception;

import org.bank.accountservice.exception.GlobalExceptionHandler.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test dédié au GlobalExceptionHandler via un petit controller de test.
 * Alternative : tester chaque méthode du handler directement.
 */
class GlobalExceptionHandlerTest {

    // Approche 1 : test unitaire direct
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("handleInitialDeposit - retourne 400")
    void handleInitialDeposit_shouldReturn400() {
        // HttpServletRequest mocké
        var request = org.mockito.Mockito.mock(jakarta.servlet.http.HttpServletRequest.class);
        org.mockito.Mockito.when(request.getRequestURI()).thenReturn("/api/v1/accounts");

        var response = handler.handleInitialDeposit(
                new InitialDepositException("Initial deposit should be positive"), request);

        org.assertj.core.api.Assertions.assertThat(response.getStatusCode().value()).isEqualTo(400);
        org.assertj.core.api.Assertions.assertThat(response.getBody()).isNotNull();
        org.assertj.core.api.Assertions.assertThat(response.getBody().error()).isEqualTo("Invalid deposit");
    }

    @Test
    @DisplayName("handleCurrency - retourne 400 INVALID_CURRENCY")
    void handleCurrency_shouldReturn400() {
        var request = org.mockito.Mockito.mock(jakarta.servlet.http.HttpServletRequest.class);
        org.mockito.Mockito.when(request.getRequestURI()).thenReturn("/api/v1/accounts");

        var response = handler.handleCurrency(new AccountCurrencyException("currency not supported"), request);

        org.assertj.core.api.Assertions.assertThat(response.getStatusCode().value()).isEqualTo(400);
        org.assertj.core.api.Assertions.assertThat(response.getBody().error()).isEqualTo("INVALID_CURRENCY");
    }

    @Test
    @DisplayName("handleDuplicateAccount - retourne 409")
    void handleDuplicateAccount_shouldReturn409() {
        var request = org.mockito.Mockito.mock(jakarta.servlet.http.HttpServletRequest.class);
        org.mockito.Mockito.when(request.getRequestURI()).thenReturn("/api/v1/accounts");

        var response = handler.handleDuplicateAccount(
                new AccountAlreadyExistsByTypeException("account already exists"), request);

        org.assertj.core.api.Assertions.assertThat(response.getStatusCode().value()).isEqualTo(409);
        org.assertj.core.api.Assertions.assertThat(response.getBody().error()).isEqualTo("ACCOUNT_ALREADY_EXISTS");
    }

    @Test
    @DisplayName("handler generic - retourne 500")
    void handlerGeneric_shouldReturn500() {
        var request = org.mockito.Mockito.mock(jakarta.servlet.http.HttpServletRequest.class);
        org.mockito.Mockito.when(request.getRequestURI()).thenReturn("/api/v1/accounts");

        var response = handler.handler(new RuntimeException("boom"), request);

        org.assertj.core.api.Assertions.assertThat(response.getStatusCode().value()).isEqualTo(500);
        org.assertj.core.api.Assertions.assertThat(response.getBody().error()).isEqualTo("INTERNAL_ERROR");
    }
}