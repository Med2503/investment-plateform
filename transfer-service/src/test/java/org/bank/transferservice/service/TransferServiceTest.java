package org.bank.transferservice.service;

import org.bank.sharedevents.event.transfer.TransferCompletedEvent;
import org.bank.sharedevents.event.transfer.TransferFailedEvent;
import org.bank.transferservice.dto.CreateTransferRequest;
import org.bank.transferservice.dto.TransferResponse;
import org.bank.transferservice.entity.Transfer;
import org.bank.transferservice.entity.TransferStatus;
import org.bank.transferservice.exception.SourceAndDestinationMustBeDifferentException;
import org.bank.transferservice.mapper.TransferMapper;
import org.bank.transferservice.repository.TransferRepository;
import org.bank.transferservice.saga.TransferSagaOrchestrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock private TransferRepository transferRepository;
    @Mock private TransferMapper transferMapper;
    @Mock private KafkaTemplate<String, Object> kafkaTemplate;
    @Mock private TransferSagaOrchestrator orchestrator;

    @InjectMocks private TransferService transferService;

    private UUID sourceId;
    private UUID destinationId;
    private Transfer transfer;
    private TransferResponse response;

    @BeforeEach
    void setUp() {
        sourceId = UUID.randomUUID();
        destinationId = UUID.randomUUID();

        transfer = Transfer.builder()
                .id(UUID.randomUUID())
                .sourceAccountId(sourceId)
                .destinationAccountId(destinationId)
                .amount(new BigDecimal("100.00"))
                .currency("EUR")
                .status(TransferStatus.PENDING)
                .createdAt(Instant.now())
                .build();

        response = new TransferResponse(
                transfer.getId(), sourceId, destinationId,
                transfer.getAmount(), transfer.getCurrency(),
                transfer.getStatus(), transfer.getCreatedAt(), null, null
        );
    }

    // ---------- createTransfer ----------

    @Test
    void createTransfer_shouldSaveAndReturnResponse() {
        CreateTransferRequest request = new CreateTransferRequest(
                sourceId, destinationId, new BigDecimal("100.00"), "eur"
        );

        when(transferRepository.save(any(Transfer.class))).thenReturn(transfer);
        when(transferMapper.toResponse(transfer)).thenReturn(response);

        TransferResponse result = transferService.createTransfer(request);

        assertThat(result).isEqualTo(response);

        ArgumentCaptor<Transfer> captor = ArgumentCaptor.forClass(Transfer.class);
        verify(transferRepository).save(captor.capture());
        Transfer saved = captor.getValue();
        assertThat(saved.getSourceAccountId()).isEqualTo(sourceId);
        assertThat(saved.getDestinationAccountId()).isEqualTo(destinationId);
        assertThat(saved.getCurrency()).isEqualTo("EUR"); // uppercase
        assertThat(saved.getStatus()).isEqualTo(TransferStatus.PENDING);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void createTransfer_shouldThrow_whenSourceEqualsDestination() {
        CreateTransferRequest request = new CreateTransferRequest(
                sourceId, sourceId, new BigDecimal("100.00"), "EUR"
        );

        assertThatThrownBy(() -> transferService.createTransfer(request))
                .isInstanceOf(SourceAndDestinationMustBeDifferentException.class)
                .hasMessage("Source and Destination accounts must be different");

        verify(transferRepository, never()).save(any());
    }

    // ---------- executeTransfer : succès ----------

    @Test
    void executeTransfer_shouldCompleteAndPublishEvent() {
        when(transferRepository.findById(transfer.getId())).thenReturn(Optional.of(transfer));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transferMapper.toResponse(any(Transfer.class))).thenReturn(response);

        TransferResponse result = transferService.executeTransfer(transfer.getId());

        assertThat(result).isNotNull();
        assertThat(transfer.getStatus()).isEqualTo(TransferStatus.COMPLETED);
        assertThat(transfer.getCompletedAt()).isNotNull();

        verify(orchestrator).execute(transfer);
        verify(kafkaTemplate).send(eq("transfer-completed"), any(TransferCompletedEvent.class));
        verify(kafkaTemplate, never()).send(eq("transfer-failed"), any());
    }

    // ---------- executeTransfer : échec ----------

    @Test
    void executeTransfer_shouldMarkFailedAndPublishFailureEvent_whenOrchestratorFails() {
        when(transferRepository.findById(transfer.getId())).thenReturn(Optional.of(transfer));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("account service down"))
                .when(orchestrator).execute(transfer);

        assertThatThrownBy(() -> transferService.executeTransfer(transfer.getId()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("account service down");

        assertThat(transfer.getStatus()).isEqualTo(TransferStatus.FAILED);
        assertThat(transfer.getFailureReason()).isEqualTo("account service down");

        verify(kafkaTemplate).send(eq("transfer-failed"), any(TransferFailedEvent.class));
        verify(kafkaTemplate, never()).send(eq("transfer-completed"), any());
    }

    @Test
    void executeTransfer_shouldThrow_whenTransferNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(transferRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.executeTransfer(unknownId))
                .isInstanceOf(java.util.NoSuchElementException.class);

        verifyNoInteractions(orchestrator, kafkaTemplate);
    }
}