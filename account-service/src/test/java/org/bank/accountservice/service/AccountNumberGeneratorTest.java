package org.bank.accountservice.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import static org.assertj.core.api.Assertions.assertThat;

class AccountNumberGeneratorTest {

    private final AccountNumberGenerator generator = new AccountNumberGenerator();

    @RepeatedTest(20)
    @DisplayName("generate - préfixe TN01 et 10 chiffres")
    void generate_shouldRespectFormat() {
        String result = generator.generate();

        assertThat(result).startsWith("TN01");
        assertThat(result).hasSize(14); // "TN01" + 10 chiffres
        assertThat(result.substring(4)).matches("\\d{10}");
    }
}