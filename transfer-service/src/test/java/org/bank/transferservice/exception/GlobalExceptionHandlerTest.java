package org.bank.transferservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.bank.transferservice.controller.TransferController;
import org.bank.transferservice.service.TransferService;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TransferController.class)
class GlobalExceptionHandlerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean
    private TransferService service;

    private final UUID id = UUID.randomUUID();

    @Test
    void shouldReturn400_whenSourceEqualsDestination() throws Exception {
        String body = """
                {
                  "sourceAccountId": "%s",
                  "destinationAccountId": "%s",
                  "amount": 10.00,
                  "currency": "EUR"
                }
                """.formatted(id, id);

        when(service.createTransfer(any()))
                .thenThrow(new SourceAndDestinationMustBeDifferentException(
                        "Source and Destination accounts must be different"));

        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Source and Destination accounts must be different"));
    }

    @Test
    void shouldReturn400WithFieldErrors_whenValidationFails() throws Exception {
        // amount = 0 → viole @DecimalMin("0.01"), currency vide → @NotBlank
        String body = """
                {
                  "sourceAccountId": "%s",
                  "destinationAccountId": "%s",
                  "amount": 0.00,
                  "currency": ""
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.fields.amount").exists())
                .andExpect(jsonPath("$.fields.currency").exists());
    }

    @Test
    void shouldReturn400_whenAmountMissing() throws Exception {
        String body = """
                {
                  "sourceAccountId": "%s",
                  "destinationAccountId": "%s",
                  "currency": "EUR"
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.amount").exists());
    }

    @Test
    void shouldReturn404_whenTransferNotFound() throws Exception {
        // Simule un NoSuchElementException levée par le service
        when(service.createTransfer(any()))
                .thenThrow(new java.util.NoSuchElementException("not found"));

        String body = """
                {
                  "sourceAccountId": "%s",
                  "destinationAccountId": "%s",
                  "amount": 10.00,
                  "currency": "EUR"
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transfer not found"));
    }
}