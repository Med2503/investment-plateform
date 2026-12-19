package org.bank.transferservice.saga;

import org.bank.transferservice.client.AccountClient;
import org.bank.transferservice.entity.Transfer;
import org.bank.transferservice.saga.compensation.TransferCompensationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferSagaOrchestratorTest {

    @Mock private AccountClient accountClient;
    @Mock private TransferCompensationService compensationService;

    @InjectMocks private TransferSagaOrchestrator orchestrator;

    private Transfer transfer;

    @BeforeEach
    void setUp() {
        transfer = Transfer.builder()
                .id(UUID.randomUUID())
                .sourceAccountId(UUID.randomUUID())
                .destinationAccountId(UUID.randomUUID())
                .amount(new BigDecimal("200.00"))
                .currency("EUR")
                .build();
    }

    @Test
    void execute_shouldWithdrawThenDeposit() {
        orchestrator.execute(transfer);

        var inOrder = inOrder(accountClient);
        inOrder.verify(accountClient).withdraw(transfer.getSourceAccountId(), transfer.getAmount());
        inOrder.verify(accountClient).deposit(transfer.getDestinationAccountId(), transfer.getAmount());
        verifyNoInteractions(compensationService);
    }

    @Test
    void execute_shouldCompensate_whenDepositFailsAfterDebit() {
        doNothing().when(accountClient)
                .withdraw(transfer.getSourceAccountId(), transfer.getAmount());
        doThrow(new RuntimeException("deposit failed"))
                .when(accountClient)
                .deposit(transfer.getDestinationAccountId(), transfer.getAmount());

        assertThatThrownBy(() -> orchestrator.execute(transfer))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("deposit failed");

        verify(compensationService).compensateDebit(transfer);
    }

    @Test
    void execute_shouldNotCompensate_whenWithdrawFails() {
        doThrow(new RuntimeException("withdraw failed"))
                .when(accountClient)
                .withdraw(transfer.getSourceAccountId(), transfer.getAmount());

        assertThatThrownBy(() -> orchestrator.execute(transfer))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("withdraw failed");

        verify(compensationService, never()).compensateDebit(any());
        verify(accountClient, never()).deposit(any(), any());
    }

    @Test
    void fallbackTransfer_shouldThrowIllegalArgumentException() {
        Exception cause = new RuntimeException("cb open");

        assertThatThrownBy(() -> orchestrator.fallbackTransfer(transfer, cause))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account service not available")
                .hasCause(cause);
    }
}