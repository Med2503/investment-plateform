package org.bank.transferservice.saga;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.bank.transferservice.client.AccountClient;
import org.bank.transferservice.entity.Transfer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("resilience")
class TransferSagaOrchestratorResilienceTest {

    @Autowired private TransferSagaOrchestrator orchestrator;
    @Autowired private CircuitBreakerRegistry circuitBreakerRegistry;

    @MockBean private AccountClient accountClient;

    private Transfer transfer;

    @BeforeEach
    void setUp() {
        // Reset du circuit entre chaque test
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("account-service");
        cb.reset();

        reset(accountClient);

        transfer = Transfer.builder()
                .id(UUID.randomUUID())
                .sourceAccountId(UUID.randomUUID())
                .destinationAccountId(UUID.randomUUID())
                .amount(new BigDecimal("100.00"))
                .currency("EUR")
                .build();
    }

    @Test
    void circuitBreaker_shouldOpenAfter5Failures() {
        // L'AccountClient échoue toujours
        doThrow(new RuntimeException("account service down"))
                .when(accountClient).withdraw(any(), any());

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("account-service");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);

        // 5 appels = minimumNumberOfCalls
        // ⚠️ maxAttempts=3 → chaque appel "métier" = 3 tentatives
        // On fait donc 2 appels métier (2 × 3 = 6 tentatives) → seuil atteint
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> orchestrator.execute(transfer))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Account service not available");
        }

        // Le circuit doit maintenant être OPEN
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);
    }

    @Test
    void circuitBreaker_whenOpen_shouldRejectCallsImmediately() {
        doThrow(new RuntimeException("down"))
                .when(accountClient).withdraw(any(), any());

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("account-service");

        // Sature le circuit jusqu'à l'ouverture
        for (int i = 0; i < 2; i++) {
            try { orchestrator.execute(transfer); } catch (Exception ignored) {}
        }
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        // Reset du compteur d'invocations pour vérifier le rejet immédiat
        clearInvocations(accountClient);

        // Appel suivant → rejeté immédiatement, sans toucher au client
        assertThatThrownBy(() -> orchestrator.execute(transfer))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account service not available");

        verifyNoInteractions(accountClient); // aucune tentative réseau
    }

    @Test
    void retry_shouldRetryMaxAttemptsTimes() {
        doThrow(new RuntimeException("transient"))
                .when(accountClient).withdraw(any(), any());

        // 1 appel métier → Retry fait maxAttempts=3 tentatives
        try { orchestrator.execute(transfer); } catch (Exception ignored) {}

        // Vérifie que withdraw a été appelé 3 fois (maxAttempts)
        verify(accountClient, times(3)).withdraw(any(), any());
    }
}