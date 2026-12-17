package org.bank.accountservice.mapper;

import org.bank.accountservice.dto.AccountResponse;
import org.bank.accountservice.entity.Account;
import org.bank.accountservice.entity.AccountStatus;
import org.bank.accountservice.entity.AccountType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AccountMapperTest {

    private final AccountMapper mapper = new AccountMapper();

    @Test
    @DisplayName("toResponse - mappe correctement l'entité")
    void toResponse_shouldMapAllFields() {
        UUID id = UUID.randomUUID();
        Account account = Account.builder()
                .id(id)
                .accountNumber("TN011234567890")
                .userId("user-1")
                .balance(new BigDecimal("100.00"))
                .currency("EUR")
                .type(AccountType.SAVINGS)
                .status(AccountStatus.ACTIVE)
                .build();

        AccountResponse response = mapper.toResponse(account);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.accountNumber()).isEqualTo("TN011234567890");
        assertThat(response.userId()).isEqualTo("user-1");
        assertThat(response.balance()).isEqualByComparingTo("100.00");
        assertThat(response.currency()).isEqualTo("EUR");
        assertThat(response.type()).isEqualTo("SAVINGS");
        assertThat(response.status()).isEqualTo("ACTIVE");
    }
}