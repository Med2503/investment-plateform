package org.bank.portfolioservice.consumer;

import org.bank.sharedevents.event.trade.TradeExecutedEvent;
import org.bank.sharedevents.event.trade.TradeType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class TradeDeadLetterConsumerTest {

    private final TradeDeadLetterConsumer consumer = new TradeDeadLetterConsumer();

    @Test
    void consume_shouldNotThrow() {
        TradeExecutedEvent event = new TradeExecutedEvent(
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

        assertDoesNotThrow(() -> consumer.consume(event));
    }
}
