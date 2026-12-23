package org.bank.portfolioservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.bank.portfolioservice.dto.request.AddAssetRequest;
import org.bank.portfolioservice.dto.request.CreatePortfolioRequest;
import org.bank.portfolioservice.dto.request.SellAssetRequest;
import org.bank.portfolioservice.dto.response.PortfolioAssetResponse;
import org.bank.portfolioservice.dto.response.PortfolioResponse;
import org.bank.portfolioservice.exception.PortfolioNotFoundException;
import org.bank.portfolioservice.service.PortfolioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PortfolioController.class)
class PortfolioControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private PortfolioService service;

    private final String userId = "user-1";

    @Test
    void create_shouldReturnPortfolio() throws Exception {
        PortfolioResponse response = new PortfolioResponse(
                UUID.randomUUID(), userId, "My Portfolio", BigDecimal.ZERO, Instant.now());
        when(service.createPortfolio(eq(userId), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/portfolios")
                        .header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreatePortfolioRequest("My Portfolio"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("My Portfolio"));
    }

    @Test
    void create_shouldReturn400WhenInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/portfolios")
                        .header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreatePortfolioRequest(""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMyPortfolio_shouldReturnPortfolio() throws Exception {
        PortfolioResponse response = new PortfolioResponse(
                UUID.randomUUID(), userId, "My Portfolio", BigDecimal.ZERO, Instant.now());
        when(service.getMyPortfolio(userId)).thenReturn(response);

        mockMvc.perform(get("/api/v1/portfolios/me")
                        .header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId));
    }

    @Test
    void getMyPortfolio_shouldReturn404WhenNotFound() throws Exception {
        when(service.getMyPortfolio(userId))
                .thenThrow(new PortfolioNotFoundException("Not found"));

        mockMvc.perform(get("/api/v1/portfolios/me")
                        .header("X-User-Id", userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not found"));
    }

    @Test
    void addAsset_shouldReturnAsset() throws Exception {
        PortfolioAssetResponse response = new PortfolioAssetResponse(
                UUID.randomUUID(), "AAPL", new BigDecimal("5"), new BigDecimal("160.00"));
        when(service.addAsset(eq(userId), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/portfolios/assets")
                        .header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AddAssetRequest("AAPL", new BigDecimal("5"), new BigDecimal("160.00")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("AAPL"));
    }

    @Test
    void getAssets_shouldReturnList() throws Exception {
        when(service.getAssets(userId)).thenReturn(List.of(
                new PortfolioAssetResponse(UUID.randomUUID(), "AAPL",
                        new BigDecimal("5"), new BigDecimal("160.00"))));

        mockMvc.perform(get("/api/v1/portfolios/assets")
                        .header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].symbol").value("AAPL"));
    }

    @Test
    void sellAsset_shouldReturn200() throws Exception {
        doNothing().when(service).sellAsset(eq(userId), any());

        mockMvc.perform(post("/api/v1/portfolios/me/assets/sell")
                        .header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SellAssetRequest("AAPL", new BigDecimal("3")))))
                .andExpect(status().isOk());
    }
}