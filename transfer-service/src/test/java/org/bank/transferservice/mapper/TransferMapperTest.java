package org.bank.transferservice.mapper;

import org.bank.transferservice.dto.TransferResponse;
import org.bank.transferservice.entity.Transfer;
import org.bank.transferservice.entity.TransferStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TransferMapperTest {

    private final TransferMapper mapper = new TransferMapper();

    @Test
    void toResponse_shouldMapAllFields() {
        UUID id = UUID.randomUUID();
        UUID src = UUID.randomUUID();
        UUID dst = UUID.randomUUID();
        Instant created = Instant.now();
        Instant completed = Instant.now();

        Transfer transfer = Transfer.builder()
                .id(id)
                .sourceAccountId(src)
                .destinationAccountId(dst)
                .amount(new BigDecimal("123.45"))
                .currency("USD")
                .status(TransferStatus.COMPLETED)
                .createdAt(created)
                .completedAt(completed)
                .failureReason(null)
                .build();

        TransferResponse r = mapper.toResponse(transfer);

        assertThat(r.id()).isEqualTo(id);
        assertThat(r.sourceAccountId()).isEqualTo(src);
        assertThat(r.destinationAccountId()).isEqualTo(dst);
        assertThat(r.amount()).isEqualByComparingTo("123.45");
        assertThat(r.currency()).isEqualTo("USD");
        assertThat(r.status()).isEqualTo(TransferStatus.COMPLETED);
        assertThat(r.createdAt()).isEqualTo(created);
        assertThat(r.completedAt()).isEqualTo(completed);
        assertThat(r.failureReason()).isNull();
    }
}