package org.bank.transferservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.bank.transferservice.dto.CreateTransferRequest;
import org.bank.transferservice.dto.TransferResponse;
import org.bank.transferservice.entity.TransferStatus;
import org.bank.transferservice.exception.SourceAndDestinationMustBeDifferentException;
import org.bank.transferservice.service.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransferController.class)
class TransferControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private TransferService service;

    private final UUID source = UUID.randomUUID();
    private final UUID dest = UUID.randomUUID();

    @Test
    void createTransfer_shouldReturn201() throws Exception {
        CreateTransferRequest request = new CreateTransferRequest(
                source, dest, new BigDecimal("50.00"), "EUR"
        );
        TransferResponse response = new TransferResponse(
                UUID.randomUUID(), source, dest,
                new BigDecimal("50.00"), "EUR",
                TransferStatus.PENDING, Instant.now(), null, null
        );

        when(service.createTransfer(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceAccountId").value(source.toString()))
                .andExpect(jsonPath("$.destinationAccountId").value(dest.toString()))
                .andExpect(jsonPath("$.amount").value(50.00))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createTransfer_shouldReturn400_whenInvalidBody() throws Exception {
        CreateTransferRequest invalid = new CreateTransferRequest(
                null, dest, new BigDecimal("0.00"), ""
        );

        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTransfer_shouldPropagateDomainException() throws Exception {
        CreateTransferRequest request = new CreateTransferRequest(
                source, source, new BigDecimal("50.00"), "EUR"
        );

        when(service.createTransfer(any()))
                .thenThrow(new SourceAndDestinationMustBeDifferentException("same accounts"));

        // Adapter selon votre @ControllerAdvice (ici on suppose 400)
        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}