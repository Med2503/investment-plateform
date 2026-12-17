package org.bank.accountservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.bank.accountservice.dto.*;
import org.bank.accountservice.entity.AccountStatus;
import org.bank.accountservice.entity.AccountType;
import org.bank.accountservice.exception.AccountNotFoundException;
import org.bank.accountservice.exception.InsufficientBalanceException;
import org.bank.accountservice.service.AccountService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AccountController.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AccountService accountService;

    private final UUID accountId = UUID.randomUUID();

    private AccountResponse sampleResponse() {
        return new AccountResponse(
                accountId, "TN011234567890", "user-1",
                new BigDecimal("100.00"), "EUR",
                AccountType.CURRENT.name(), AccountStatus.ACTIVE.name()
        );
    }

    @Test
    @DisplayName("POST /api/v1/accounts - crée un compte et retourne 200")
    void createAccount_shouldReturnAccountResponse() throws Exception {
        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.CURRENT, "EUR", new BigDecimal("50.00"));
        when(accountService.createAccount(eq("user-1"), any(CreateAccountRequest.class)))
                .thenReturn(sampleResponse());

        mockMvc.perform(post("/api/v1/accounts")
                        .header("X-User-Id", "user-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(accountId.toString()))
                .andExpect(jsonPath("$.accountNumber").value("TN011234567890"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(accountService).createAccount(eq("user-1"), any(CreateAccountRequest.class));
    }

    @Test
    @DisplayName("POST /api/v1/accounts - 400 si la requête est invalide (currency vide)")
    void createAccount_shouldReturn400_whenInvalidRequest() throws Exception {
        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.CURRENT, "", new BigDecimal("50.00"));

        mockMvc.perform(post("/api/v1/accounts")
                        .header("X-User-Id", "user-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }

    @Test
    @DisplayName("POST /api/v1/accounts - 400 si header X-User-Id manquant")
    void createAccount_shouldReturn400_whenHeaderMissing() throws Exception {
        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.CURRENT, "EUR", new BigDecimal("50.00"));

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/v1/accounts/{id} - retourne le compte")
    void getAccount_shouldReturnAccount() throws Exception {
        when(accountService.getAccountById(accountId)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/v1/accounts/{id}", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(accountId.toString()));
    }

    @Test
    @DisplayName("GET /api/v1/accounts/{id} - 404 si compte introuvable")
    void getAccount_shouldReturn404_whenNotFound() throws Exception {
        when(accountService.getAccountById(accountId))
                .thenThrow(new AccountNotFoundException("Account not found"));

        mockMvc.perform(get("/api/v1/accounts/{id}", accountId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ACCOUNT_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET /api/v1/accounts - retourne la liste des comptes de l'utilisateur")
    void getAccounts_shouldReturnList() throws Exception {
        when(accountService.getUserAccounts("user-1")).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/v1/accounts").header("X-User-Id", "user-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountNumber").value("TN011234567890"));
    }

    @Test
    @DisplayName("PATCH /api/v1/accounts/{id}/status - met à jour le statut")
    void updateStatus_shouldReturnUpdatedAccount() throws Exception {
        AccountStatusRequest request = new AccountStatusRequest(AccountStatus.BLOCKED);
        AccountResponse updated = new AccountResponse(
                accountId, "TN011234567890", "user-1",
                new BigDecimal("100.00"), "EUR",
                AccountType.CURRENT.name(), AccountStatus.BLOCKED.name());
        when(accountService.updateStatus(accountId, AccountStatus.BLOCKED)).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/accounts/{id}/status", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));
    }

    @Test
    @DisplayName("POST /api/v1/accounts/{id}/deposit - dépose un montant")
    void deposit_shouldReturnUpdatedAccount() throws Exception {
        BalanceOperationRequest request = new BalanceOperationRequest(new BigDecimal("25.00"));
        when(accountService.deposit(accountId, new BigDecimal("25.00"))).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/v1/accounts/{id}/deposit", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /api/v1/accounts/{id}/withdraw - 406 si solde insuffisant")
    void withdraw_shouldReturn406_whenInsufficientBalance() throws Exception {
        BalanceOperationRequest request = new BalanceOperationRequest(new BigDecimal("9999.00"));
        when(accountService.withdraw(accountId, new BigDecimal("9999.00")))
                .thenThrow(new InsufficientBalanceException("Insuffisant balance"));

        mockMvc.perform(post("/api/v1/accounts/{id}/withdraw", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.error").value("INSUFFISANT-BALANCE"));
    }

    @Test
    @DisplayName("DELETE /api/v1/accounts/{id} - supprime le compte")
    void deleteAccount_shouldReturn200() throws Exception {
        doNothing().when(accountService).deleteAccount(accountId);

        mockMvc.perform(delete("/api/v1/accounts/{id}", accountId))
                .andExpect(status().isOk());

        verify(accountService).deleteAccount(accountId);
    }
}