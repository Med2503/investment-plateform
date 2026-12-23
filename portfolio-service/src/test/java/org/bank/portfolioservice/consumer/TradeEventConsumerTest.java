package org.bank.portfolioservice.consumer;

import org.bank.portfolioservice.service.EventProcessingService;
import org.bank.portfolioservice.service.PortfolioService;
import org.bank.sharedevents.event.trade.TradeExecutedEvent;
import org.bank.sharedevents.event.trade.TradeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TradeEventConsumerTest {

    @Mock private PortfolioService portfolioService;
    @Mock private EventProcessingService eventProcessingService;
    @InjectMocks private TradeEventConsumer consumer;

    private TradeExecutedEvent buildEvent() {
        return new TradeExecutedEvent(
                UUID.randomUUID(),
                "user-1",
                UUID.randomUUID(),
                "AAPL",
                new BigDecimal("5"),
                new BigDecimal("150.00"),
                TradeType.BUY,
                new BigDecimal("150.00"),
                Instant.now()
        );
    }

    @Test
    void consume_shouldProcessWhenNotAlreadyProcessed() {
        TradeExecutedEvent event = buildEvent();
        when(eventProcessingService.alreadyProcessed(event.tradeId())).thenReturn(false);

        consumer.consume(event);

        verify(portfolioService).processTradeEvent(event);
        verify(eventProcessingService).markProcessed(event.tradeId(), "TradeExecutedEvent");
    }

    @Test
    void consume_shouldSkipWhenAlreadyProcessed() {
        TradeExecutedEvent event = buildEvent();
        when(eventProcessingService.alreadyProcessed(event.tradeId())).thenReturn(true);

        consumer.consume(event);

        verify(portfolioService, never()).processTradeEvent(any());
        verify(eventProcessingService, never()).markProcessed(any(), any());
    }
}