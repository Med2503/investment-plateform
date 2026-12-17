package org.bank.accountservice.kafka;

import org.bank.sharedevents.event.audit.AuditEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditEventProducerTest {

    @Mock
    private KafkaTemplate<String, AuditEvent> kafkaTemplate;

    @InjectMocks
    private AuditEventProducer producer;

    @Test
    @DisplayName("publish - envoie l'événement sur le topic audit-events")
    void publish_shouldSendToTopic() {
        AuditEvent event = AuditEvent.builder()
                .eventType("CREATE_ACCOUNT")
                .accountId("acc-1")
                .userId("user-1")
                .timestamp(Instant.now())
                .details("New Account is created")
                .build();

        producer.publish(event);

        ArgumentCaptor<String> topicCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(kafkaTemplate).send(topicCaptor.capture(), eventCaptor.capture());

        assertThat(topicCaptor.getValue()).isEqualTo("audit-events");
        assertThat(eventCaptor.getValue()).isEqualTo(event);
    }
}