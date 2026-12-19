package org.bank.transferservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.bank.transferservice.config.kafkaTopicConfig;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaTopicConfigTest {

    private final kafkaTopicConfig config = new kafkaTopicConfig();

    @Test
    void transferCompletedTopic_shouldHaveExpectedConfig() {
        NewTopic topic = config.transferCompletedTopic();
        assertThat(topic.name()).isEqualTo("transfer-completed");
        assertThat(topic.numPartitions()).isEqualTo(3);
        assertThat(topic.replicationFactor()).isEqualTo((short) 1);
    }

    @Test
    void transferFailedTopic_shouldHaveExpectedConfig() {
        NewTopic topic = config.transferFailedTopic();
        assertThat(topic.name()).isEqualTo("transfer-failed");
        assertThat(topic.numPartitions()).isEqualTo(3);
        assertThat(topic.replicationFactor()).isEqualTo((short) 1);
    }
}