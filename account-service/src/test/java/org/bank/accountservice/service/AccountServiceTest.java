package org.bank.accountservice.service;

import org.bank.accountservice.dto.AccountResponse;
import org.bank.accountservice.dto.CreateAccountRequest;
import org.bank.accountservice.entity.Account;
import org.bank.accountservice.entity.AccountStatus;
import org.bank.accountservice.entity.AccountType;
import org.bank.accountservice.exception.*;
import org.bank.accountservice.kafka.AuditEventProducer;
import org.bank.accountservice.mapper.AccountMapper;
import org.bank.accountservice.repository.AccountRepository;
import org.bank.sharedevents.event.audit.AuditEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountNumberGenerator generator;

    @Mock
    private AccountMapper accountMapper;

    @Mock
    private AccountStatusValidator accountStatusValidator;

    @Mock
    private AccountValidator accountValidator;

    @Mock
    private AuditEventProducer auditEventProducer;

    @InjectMocks
    private AccountService accountService;

    private UUID accountId;
    private Account account;
    private AccountResponse accountResponse;

    @BeforeEach
    void setUp() {
        accountId = UUID.randomUUID();
        account = Account.builder()
                .id(accountId)
                .accountNumber("TN011234567890")
                .userId("user-1")
                .balance(new BigDecimal("100.00"))
                .currency("EUR")
                .type(AccountType.CURRENT)
                .status(AccountStatus.ACTIVE)
                .build();
        accountResponse = new AccountResponse(
                accountId, "TN011234567890", "user-1",
                new BigDecimal("100.00"), "EUR",
                AccountType.CURRENT.name(), AccountStatus.ACTIVE.name());
    }

    // ---------- createAccount ----------

    @Test
    @DisplayName("createAccount - crée un compte, sauvegarde et publie un AuditEvent")
    void createAccount_shouldSaveAndPublishEvent() {
        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.CURRENT, "EUR", new BigDecimal("50.00"));
        when(generator.generate()).thenReturn("TN011234567890");
        when(accountRepository.existsByAccountNumber("TN011234567890")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenReturn(account);
        when(accountMapper.toResponse(account)).thenReturn(accountResponse);

        AccountResponse result = accountService.createAccount("user-1", request);

        assertThat(result).isEqualTo(accountResponse);
        verify(accountValidator).validateCurrency("EUR");
        verify(accountValidator).validateAccountByUserIdAndType("user-1", request);
        verify(accountValidator, never()).validateInitialDeposit(any());
        verify(accountRepository).save(any(Account.class));

        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventProducer).publish(eventCaptor.capture());
        AuditEvent event = eventCaptor.getValue();
        assertThat(event.getEventType()).isEqualTo("CREATE_ACCOUNT");
        assertThat(event.getAccountId()).isEqualTo(accountId.toString());
        assertThat(event.getUserId()).isEqualTo("user-1");
    }

    @Test
    @DisplayName("createAccount - validation initialDeposit si négatif")
    void createAccount_shouldValidateNegativeInitialDeposit() {
        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.CURRENT, "EUR", new BigDecimal("-10.00"));
        doThrow(new InitialDepositException("Initial deposit should be positive"))
                .when(accountValidator).validateInitialDeposit(new BigDecimal("-10.00"));

        assertThatThrownBy(() -> accountService.createAccount("user-1", request))
                .isInstanceOf(InitialDepositException.class);

        verify(accountRepository, never()).save(any());
        verify(auditEventProducer, never()).publish(any());
    }

    @Test
    @DisplayName("createAccount - retry si accountNumber déjà existant")
    void createAccount_shouldRetryOnExistingAccountNumber() {
        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.CURRENT, "EUR", new BigDecimal("50.00"));
        when(generator.generate())
                .thenReturn("TN011111111111", "TN012222222222");
        when(accountRepository.existsByAccountNumber("TN011111111111")).thenReturn(true);
        when(accountRepository.existsByAccountNumber("TN012222222222")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenReturn(account);
        when(accountMapper.toResponse(account)).thenReturn(accountResponse);

        accountService.createAccount("user-1", request);

        verify(generator, times(2)).generate();
        verify(accountRepository, times(2)).existsByAccountNumber(anyString());
    }

    // ---------- getAccountById ----------

    @Test
    @DisplayName("getAccountById - retourne le compte")
    void getAccountById_shouldReturnAccount() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountMapper.toResponse(account)).thenReturn(accountResponse);

        AccountResponse result = accountService.getAccountById(accountId);

        assertThat(result).isEqualTo(accountResponse);
    }

    @Test
    @DisplayName("getAccountById - lève AccountNotFoundException")
    void getAccountById_shouldThrow_whenNotFound() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountById(accountId))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining(accountId.toString());
    }

    // ---------- getUserAccounts ----------

    @Test
    @DisplayName("getUserAccounts - mappe les comptes de l'utilisateur")
    void getUserAccounts_shouldReturnMappedList() {
        when(accountRepository.findAllByUserId("user-1")).thenReturn(List.of(account));
        when(accountMapper.toResponse(account)).thenReturn(accountResponse);

        List<AccountResponse> result = accountService.getUserAccounts("user-1");

        assertThat(result).hasSize(1).containsExactly(accountResponse);
    }

    // ---------- updateStatus ----------

    @Test
    @DisplayName("updateStatus - met à jour le statut et publie un événement")
    void updateStatus_shouldUpdateAndPublishEvent() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(accountMapper.toResponse(account)).thenReturn(accountResponse);

        accountService.updateStatus(accountId, AccountStatus.BLOCKED);

        assertThat(account.getStatus()).isEqualTo(AccountStatus.BLOCKED);
        verify(accountStatusValidator).validate(AccountStatus.ACTIVE, AccountStatus.BLOCKED);

        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventProducer).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getEventType()).isEqualTo("ACCOUNT_STATUS_UPDATED");
    }

    @Test
    @DisplayName("updateStatus - lève AccountNotFoundException")
    void updateStatus_shouldThrow_whenNotFound() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.updateStatus(accountId, AccountStatus.BLOCKED))
                .isInstanceOf(AccountNotFoundException.class);
    }

    // ---------- deposit ----------

    @Test
    @DisplayName("deposit - ajoute le montant au solde et publie un événement")
    void deposit_shouldIncreaseBalance() {
        BigDecimal amount = new BigDecimal("50.00");
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(accountMapper.toResponse(account)).thenReturn(accountResponse);

        accountService.deposit(accountId, amount);

        assertThat(account.getBalance()).isEqualByComparingTo("150.00");
        verify(accountValidator).validateAmount(amount);
        verify(accountValidator).validateAccountActive(accountId);

        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventProducer).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getEventType()).isEqualTo("DEPOSIT_AMOUNT");
    }

    @Test
    @DisplayName("deposit - lève AccountNotFoundException")
    void deposit_shouldThrow_whenAccountNotFound() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.deposit(accountId, new BigDecimal("10.00")))
                .isInstanceOf(AccountNotFoundException.class);
    }

    // ---------- withdraw ----------

    @Test
    @DisplayName("withdraw - soustrait le montant du solde et publie un événement")
    void withdraw_shouldDecreaseBalance() {
        BigDecimal amount = new BigDecimal("40.00");
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(accountMapper.toResponse(account)).thenReturn(accountResponse);

        accountService.withdraw(accountId, amount);

        assertThat(account.getBalance()).isEqualByComparingTo("60.00");
        verify(accountValidator).validateBalance(accountId, amount);
        verify(accountValidator).validateAmount(amount);
        verify(accountStatusValidator).validateActiveStatus(accountId);

        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventProducer).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getEventType()).isEqualTo("WITHDRAW_MONEY");
    }

    @Test
    @DisplayName("withdraw - lève InsufficientBalanceException")
    void withdraw_shouldThrow_whenInsufficientBalance() {
        BigDecimal amount = new BigDecimal("500.00");
        doThrow(new InsufficientBalanceException("Insuffisant balance"))
                .when(accountValidator).validateBalance(accountId, amount);

        assertThatThrownBy(() -> accountService.withdraw(accountId, amount))
                .isInstanceOf(InsufficientBalanceException.class);

        verify(accountRepository, never()).save(any());
        verify(auditEventProducer, never()).publish(any());
    }

    // ---------- deleteAccount ----------

    @Test
    @DisplayName("deleteAccount - supprime le compte")
    void deleteAccount_shouldDelete() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        accountService.deleteAccount(accountId);

        verify(accountRepository).delete(account);
    }

    @Test
    @DisplayName("deleteAccount - lève exception si compte introuvable")
    void deleteAccount_shouldThrow_whenNotFound() {
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.deleteAccount(accountId))
                .isInstanceOf(java.util.NoSuchElementException.class);
    }
}