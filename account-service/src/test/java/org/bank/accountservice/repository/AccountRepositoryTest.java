package org.bank.accountservice.repository;

import org.bank.accountservice.entity.Account;
import org.bank.accountservice.entity.AccountStatus;
import org.bank.accountservice.entity.AccountType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class AccountRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    private Account saved;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        saved = accountRepository.save(Account.builder()
                .accountNumber("TN011234567890")
                .userId("user-1")
                .balance(new BigDecimal("100.00"))
                .currency("EUR")
                .type(AccountType.CURRENT)
                .status(AccountStatus.ACTIVE)
                .build());
    }

    @Test
    @DisplayName("existsByAccountNumber - true si existe")
    void existsByAccountNumber_shouldReturnTrue() {
        assertThat(accountRepository.existsByAccountNumber("TN011234567890")).isTrue();
        assertThat(accountRepository.existsByAccountNumber("TN010000000000")).isFalse();
    }

    @Test
    @DisplayName("existsByUserIdAndType - true si combiné existe")
    void existsByUserIdAndType_shouldReturnTrue() {
        assertThat(accountRepository.existsByUserIdAndType("user-1", AccountType.CURRENT)).isTrue();
        assertThat(accountRepository.existsByUserIdAndType("user-1", AccountType.SAVINGS)).isFalse();
        assertThat(accountRepository.existsByUserIdAndType("user-2", AccountType.CURRENT)).isFalse();
    }

    @Test
    @DisplayName("findAllByUserId - retourne les comptes de l'utilisateur")
    void findAllByUserId_shouldReturnUserAccounts() {
        List<Account> accounts = accountRepository.findAllByUserId("user-1");
        assertThat(accounts).hasSize(1);
        assertThat(accounts.get(0).getAccountNumber()).isEqualTo("TN011234567890");
    }

    @Test
    @DisplayName("findByIdAndUserId - retourne le compte correspondant")
    void findByIdAndUserId_shouldReturnAccount() {
        assertThat(accountRepository.findByIdAndUserId(saved.getId(), "user-1")).isPresent();
        assertThat(accountRepository.findByIdAndUserId(saved.getId(), "user-2")).isEmpty();
    }
}