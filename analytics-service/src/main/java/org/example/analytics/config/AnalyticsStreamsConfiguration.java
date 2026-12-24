package org.example.analytics.config;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.serialization.Deserializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.state.KeyValueStore;
import org.example.analytics.model.AccountTransactionEvent;
import org.example.analytics.model.TransactionTotals;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaStreamsDefaultConfiguration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.KafkaStreamsConfiguration;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.config.TopicBuilder;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import static org.apache.kafka.streams.StreamsConfig.*;

@Configuration
@EnableKafkaStreams
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class AnalyticsStreamsConfiguration {
    public static final String STORE_NAME = "account-monthly-totals";
    public static final String TRANSACTIONS_TOPIC = "bank-transactions";

    @Bean
    NewTopic bankTransactionsTopic() {
        return TopicBuilder.name(TRANSACTIONS_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    KafkaAdmin kafkaAdmin(@Value("${spring.kafka.bootstrap-servers:localhost:9092}") String bootstrapServers) {
        return new KafkaAdmin(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers));
    }

    @Bean
    SmartInitializingSingleton initializeKafkaTopicsBeforeStreams(KafkaAdmin kafkaAdmin) {
        return kafkaAdmin::initialize;
    }

    @Bean(name = KafkaStreamsDefaultConfiguration.DEFAULT_STREAMS_CONFIG_BEAN_NAME)
    KafkaStreamsConfiguration kafkaStreamsConfiguration(
            @Value("${spring.kafka.bootstrap-servers:localhost:9092}") String bootstrapServers,
            @Value("${spring.application.name:analytics-service}") String applicationName) {
        Map<String, Object> properties = new HashMap<>();
        properties.put(APPLICATION_ID_CONFIG, applicationName + "-streams");
        properties.put(BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        properties.put(DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        properties.put(DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        properties.put(STATE_DIR_CONFIG, "data/analytics-state");
        return new KafkaStreamsConfiguration(properties);
    }

    @Bean
    KStream<String, AccountTransactionEvent> accountTransactionStream(StreamsBuilder builder) {
        Serde<AccountTransactionEvent> eventSerde = jsonSerde(AccountTransactionEvent.class);
        Serde<TransactionTotals> totalsSerde = jsonSerde(TransactionTotals.class);
        KStream<String, AccountTransactionEvent> transactions = builder.stream(
                TRANSACTIONS_TOPIC, Consumed.with(Serdes.String(), eventSerde));
        transactions
                .groupBy((key, event) -> event.accountId() + "|" + YearMonth
                        .from(event.occurredAt().atZone(ZoneOffset.UTC)), Grouped.with(Serdes.String(), eventSerde))
                .aggregate(() -> new TransactionTotals(0, 0, 0, 0, 0), (key, event, totals) -> totals.add(event),
                        Materialized.<String, TransactionTotals, KeyValueStore<org.apache.kafka.common.utils.Bytes, byte[]>>
                                as(STORE_NAME).withKeySerde(Serdes.String()).withValueSerde(totalsSerde));
        return transactions;
    }

    static <T> Serde<T> jsonSerde(Class<T> type) {
        Serializer<T> serializer = new org.springframework.kafka.support.serializer.JacksonJsonSerializer<>();
        var deserializer = new org.springframework.kafka.support.serializer.JacksonJsonDeserializer<>(type);
        deserializer.setUseTypeHeaders(false);
        return Serdes.serdeFrom(serializer, deserializer);
    }
}
