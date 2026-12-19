package org.bank.transferservice;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.bank.sharedevents.event.transfer.TransferCompletedEvent;
import org.bank.sharedevents.event.transfer.TransferFailedEvent;
import org.bank.transferservice.client.AccountClient;
import org.bank.transferservice.dto.CreateTransferRequest;
import org.bank.transferservice.dto.TransferResponse;
import org.bank.transferservice.entity.Transfer;
import org.bank.transferservice.entity.TransferStatus;
import org.bank.transferservice.repository.TransferRepository;
import org.bank.transferservice.service.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
@Testcontainers
class TransferServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.0"));

    @DynamicPropertySource
    static void kafkaProps(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @Autowired private TransferService transferService;
    @Autowired private TransferRepository transferRepository;
    @Autowired private KafkaTemplate<String, Object> kafkaTemplate;

    // On mocke le client Feign : pas de vrai account-service dans ce test
    @MockBean private AccountClient accountClient;

    private UUID sourceId;
    private UUID destinationId;

    @BeforeEach
    void setUp() {
        transferRepository.deleteAll();
        sourceId = UUID.randomUUID();
        destinationId = UUID.randomUUID();
    }

    // ---------- createTransfer ----------

    @Test
    void createTransfer_shouldPersistInDatabase() {
        CreateTransferRequest request = new CreateTransferRequest(
                sourceId, destinationId, new BigDecimal("100.00"), "eur"
        );

        TransferResponse response = transferService.createTransfer(request);

        assertThat(response.id()).isNotNull();
        assertThat(response.status()).isEqualTo(TransferStatus.PENDING);
        assertThat(response.currency()).isEqualTo("EUR");
        assertThat(response.createdAt()).isNotNull();

        Transfer persisted = transferRepository.findById(response.id()).orElseThrow();
        assertThat(persisted.getAmount()).isEqualByComparingTo("100.00");
        assertThat(persisted.getSourceAccountId()).isEqualTo(sourceId);
    }

    @Test
    void createTransfer_shouldRejectSameAccounts() {
        CreateTransferRequest request = new CreateTransferRequest(
                sourceId, sourceId, new BigDecimal("10.00"), "EUR"
        );

        assertThatThrownBy(() -> transferService.createTransfer(request))
                .isInstanceOf(org.bank.transferservice.exception
                        .SourceAndDestinationMustBeDifferentException.class);

        assertThat(transferRepository.count()).isZero();
    }

    // ---------- executeTransfer : succès + event Kafka ----------

    @Test
    void executeTransfer_shouldCompleteAndPublishCompletedEvent() {
        doNothing().when(accountClient).withdraw(any(), any());
        doNothing().when(accountClient).deposit(any(), any());

        TransferResponse created = transferService.createTransfer(
                new CreateTransferRequest(sourceId, destinationId,
                        new BigDecimal("50.00"), "EUR")
        );

        TransferResponse executed = transferService.executeTransfer(created.id());

        assertThat(executed.status()).isEqualTo(TransferStatus.COMPLETED);
        assertThat(executed.completedAt()).isNotNull();

        Transfer persisted = transferRepository.findById(created.id()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(TransferStatus.COMPLETED);

        // Vérifie qu'un event a été publié sur "transfer-completed"
        var consumer = buildConsumer(TransferCompletedEvent.class);
        consumer.subscribe(java.util.List.of("transfer-completed"));

        ConsumerRecord<String, TransferCompletedEvent> record =
                KafkaTestUtils.getSingleRecord(consumer, "transfer-completed", Duration.ofSeconds(10));

        assertThat(record.value().transferId()).isEqualTo(created.id());
        assertThat(record.value().sourceAccountId()).isEqualTo(sourceId);
        assertThat(record.value().destinationAccountId()).isEqualTo(destinationId);
        assertThat(record.value().amount()).isEqualByComparingTo("50.00");

        consumer.close();
    }

    // ---------- executeTransfer : échec + event Kafka ----------

    @Test
    void executeTransfer_shouldFailAndPublishFailedEvent() {
        doNothing().when(accountClient).withdraw(any(), any());
        doThrow(new RuntimeException("account service unavailable"))
                .when(accountClient).deposit(any(), any());

        TransferResponse created = transferService.createTransfer(
                new CreateTransferRequest(sourceId, destinationId,
                        new BigDecimal("75.00"), "EUR")
        );

        assertThatThrownBy(() -> transferService.executeTransfer(created.id()))
                .isInstanceOf(RuntimeException.class);

        Transfer persisted = transferRepository.findById(created.id()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(TransferStatus.FAILED);
        assertThat(persisted.getFailureReason()).contains("account service unavailable");

        var consumer = buildConsumer(TransferFailedEvent.class);
        consumer.subscribe(java.util.List.of("transfer-failed"));

        ConsumerRecord<String, TransferFailedEvent> record =
                KafkaTestUtils.getSingleRecord(consumer, "transfer-failed", Duration.ofSeconds(10));

        assertThat(record.value().transferId()).isEqualTo(created.id());
        assertThat(record.value().failureReason()).contains("account service unavailable");

        consumer.close();
    }

    // utilitaire : consumer JSON typé

    private <T> Consumer<String, T> buildConsumer(Class<T> type) {
        Map<String, Object> props = KafkaTestUtils.consumerProps(
                "test-group-" + UUID.randomUUID(), "true", kafka.getBootstrapServers()
        );
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, type.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return new DefaultKafkaConsumerFactory<>(props).createConsumer();
    }
}
