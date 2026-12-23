package org.bank.portfolioservice.service;


import org.bank.portfolioservice.repository.ProcessedEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventProcessingServiceTest {

    @Mock private ProcessedEventRepository repository;
    @InjectMocks private EventProcessingService service;

    @Test
    void alreadyProcessed_shouldReturnTrueWhenExists() {
        UUID id = UUID.randomUUID();
        when(repository.existsByEventId(id)).thenReturn(true);

        assertTrue(service.alreadyProcessed(id));
    }

    @Test
    void alreadyProcessed_shouldReturnFalseWhenNotExists() {
        UUID id = UUID.randomUUID();
        when(repository.existsByEventId(id)).thenReturn(false);

        assertFalse(service.alreadyProcessed(id));
    }

    @Test
    void markProcessed_shouldSaveEvent() {
        UUID id = UUID.randomUUID();

        service.markProcessed(id, "TradeExecutedEvent");

        verify(repository).save(argThat(e ->
                e.getEventId().equals(id) &&
                        e.getEventType().equals("TradeExecutedEvent") &&
                        e.getProcessedAt() != null));
    }
}