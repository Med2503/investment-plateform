package org.bank.transferservice.saga.compensation;

import org.bank.transferservice.client.AccountClient;
import org.bank.transferservice.entity.Transfer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TransferCompensationServiceTest {

    @Mock private AccountClient accountClient;
    @InjectMocks private TransferCompensationService compensationService;

    @Test
    void compensateDebit_shouldDepositBackToSource() {
        Transfer transfer = Transfer.builder()
                .id(UUID.randomUUID())
                .sourceAccountId(UUID.randomUUID())
                .destinationAccountId(UUID.randomUUID())
                .amount(new BigDecimal("75.50"))
                .currency("EUR")
                .build();

        compensationService.compensateDebit(transfer);

        verify(accountClient).deposit(transfer.getSourceAccountId(), transfer.getAmount());
    }
}