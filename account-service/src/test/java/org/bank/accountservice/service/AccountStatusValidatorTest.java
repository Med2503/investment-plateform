package org.bank.accountservice.service;

import org.bank.accountservice.entity.Account;
import org.bank.accountservice.entity.AccountStatus;
import org.bank.accountservice.exception.AccountNotFoundException;
import org.bank.accountservice.repository.AccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountStatusValidatorTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountStatusValidator validator;

    private final UUID accountId = UUID.randomUUID();

    @Test
    @DisplayName("validate - lève si statut courant CLOSED")
    void validate_shouldThrow_whenCurrentClosed() {
        assertThatThrownBy(() -> validator.validate(AccountStatus.CLOSED, AccountStatus.ACTIVE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("closed");
    }

    @Test
    @DisplayName("validate - BLOCKED -> CLOSED autorisé")
    void validate_shouldAllow_blockedToClosed() {
        assertThatCode(() -> validator.validate(AccountStatus.BLOCKED, AccountStatus.CLOSED))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validate - ACTIVE -> PENDING refusé")
    void validate_shouldThrow_activeToPending() {
        assertThatThrownBy(() -> validator.validate(AccountStatus.ACTIVE, AccountStatus.PENDING))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("pending");
    }

    @Test
    @DisplayName("validate - ACTIVE -> BLOCKED autorisé")
    void validate_shouldAllow_activeToBlocked() {
        assertThatCode(() -> validator.validate(AccountStatus.ACTIVE, AccountStatus.BLOCKED))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validateActiveStatus - OK si ACTIVE")
    void validateActiveStatus_shouldPass() {
        Account account = Account.builder().id(accountId).status(AccountStatus.ACTIVE).build();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatCode(() -> validator.validateActiveStatus(accountId))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validateActiveStatus - lève si non ACTIVE")
    void validateActiveStatus_shouldThrow_whenNotActive() {
        Account account = Account.builder().id(accountId).status(AccountStatus.CLOSED).build();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> validator.validateActiveStatus(accountId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("validateActiveStatus - lève AccountNotFoundException")
    void validateActiveStatus_shouldThrow_whenNotFound() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> validator.validateActiveStatus(accountId))
                .isInstanceOf(AccountNotFoundException.class);
    }
}