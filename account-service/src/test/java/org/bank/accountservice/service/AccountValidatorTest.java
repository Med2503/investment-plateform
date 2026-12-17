package org.bank.accountservice.service;

import org.bank.accountservice.dto.CreateAccountRequest;
import org.bank.accountservice.entity.Account;
import org.bank.accountservice.entity.AccountStatus;
import org.bank.accountservice.entity.AccountType;
import org.bank.accountservice.exception.*;
import org.bank.accountservice.repository.AccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountValidatorTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountValidator accountValidator;

    private final UUID accountId = UUID.randomUUID();

    // ---------- validateAmount ----------

    @Test
    @DisplayName("validateAmount - lève InvalidAmountException si null")
    void validateAmount_shouldThrow_whenNull() {
        assertThatThrownBy(() -> accountValidator.validateAmount(null))
                .isInstanceOf(InvalidAmountException.class)
                .hasMessage("Amount is mandatory");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-100.50"})
    @DisplayName("validateAmount - lève InvalidAmountException si <= 0")
    void validateAmount_shouldThrow_whenNotPositive(String value) {
        assertThatThrownBy(() -> accountValidator.validateAmount(new BigDecimal(value)))
                .isInstanceOf(InvalidAmountException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "0.01", "100.50"})
    @DisplayName("validateAmount - ne lève rien si > 0")
    void validateAmount_shouldPass_whenPositive(String value) {
        assertThatCode(() -> accountValidator.validateAmount(new BigDecimal(value)))
                .doesNotThrowAnyException();
    }

    // ---------- validateAccountActive ----------

    @Test
    @DisplayName("validateAccountActive - OK si ACTIVE")
    void validateAccountActive_shouldPass_whenActive() {
        Account account = Account.builder().id(accountId).status(AccountStatus.ACTIVE).build();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatCode(() -> accountValidator.validateAccountActive(accountId))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validateAccountActive - lève IllegalStateException si BLOCKED")
    void validateAccountActive_shouldThrow_whenBlocked() {
        Account account = Account.builder().id(accountId).status(AccountStatus.BLOCKED).build();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountValidator.validateAccountActive(accountId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not active");
    }

    @Test
    @DisplayName("validateAccountActive - lève AccountNotFoundException si absent")
    void validateAccountActive_shouldThrow_whenNotFound() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountValidator.validateAccountActive(accountId))
                .isInstanceOf(AccountNotFoundException.class);
    }

    // ---------- validateBalance ----------

    @Test
    @DisplayName("validateBalance - OK si solde suffisant")
    void validateBalance_shouldPass_whenSufficient() {
        Account account = Account.builder().balance(new BigDecimal("100.00")).build();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatCode(() -> accountValidator.validateBalance(accountId, new BigDecimal("50.00")))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validateBalance - lève InsufficientBalanceException")
    void validateBalance_shouldThrow_whenInsufficient() {
        Account account = Account.builder().balance(new BigDecimal("10.00")).build();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountValidator.validateBalance(accountId, new BigDecimal("50.00")))
                .isInstanceOf(InsufficientBalanceException.class);
    }

    // ---------- validateCurrency ----------

    @ParameterizedTest
    @ValueSource(strings = {"EUR", "USD", "TND"})
    @DisplayName("validateCurrency - OK pour devises supportées")
    void validateCurrency_shouldPass_forSupported(String currency) {
        assertThatCode(() -> accountValidator.validateCurrency(currency))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validateCurrency - lève AccountCurrencyException pour devise non supportée")
    void validateCurrency_shouldThrow_whenUnsupported() {
        assertThatThrownBy(() -> accountValidator.validateCurrency("GBP"))
                .isInstanceOf(AccountCurrencyException.class)
                .hasMessageContaining("GBP");
    }

    // ---------- validateInitialDeposit ----------

    @Test
    @DisplayName("validateInitialDeposit - lève InitialDepositException si négatif")
    void validateInitialDeposit_shouldThrow_whenNegative() {
        assertThatThrownBy(() -> accountValidator.validateInitialDeposit(new BigDecimal("-5.00")))
                .isInstanceOf(InitialDepositException.class);
    }

    @Test
    @DisplayName("validateInitialDeposit - OK si positif ou null")
    void validateInitialDeposit_shouldPass() {
        assertThatCode(() -> accountValidator.validateInitialDeposit(new BigDecimal("10.00")))
                .doesNotThrowAnyException();
        assertThatCode(() -> accountValidator.validateInitialDeposit(null))
                .doesNotThrowAnyException();
    }

    // ---------- validateUniqueAccountType ----------

    @Test
    @DisplayName("validateUniqueAccountType - lève si existe déjà")
    void validateUniqueAccountType_shouldThrow_whenExists() {
        assertThatThrownBy(() -> accountValidator.validateUniqueAccountType(true))
                .isInstanceOf(AccountAlreadyExistsByTypeException.class);
    }

    @Test
    @DisplayName("validateUniqueAccountType - OK si n'existe pas")
    void validateUniqueAccountType_shouldPass_whenNotExists() {
        assertThatCode(() -> accountValidator.validateUniqueAccountType(false))
                .doesNotThrowAnyException();
    }

    // ---------- validateAccountByUserIdAndType ----------

    @Test
    @DisplayName("validateAccountByUserIdAndType - lève si combiné existe")
    void validateAccountByUserIdAndType_shouldThrow_whenExists() {
        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.CURRENT, "EUR", BigDecimal.ZERO);
        when(accountRepository.existsByUserIdAndType("user-1", AccountType.CURRENT))
                .thenReturn(true);

        assertThatThrownBy(() -> accountValidator.validateAccountByUserIdAndType("user-1", request))
                .isInstanceOf(AccountExistsByUserIdAndType.class);
    }
}