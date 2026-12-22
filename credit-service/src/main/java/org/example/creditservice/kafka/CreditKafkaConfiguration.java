package org.example.creditservice.kafka;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

@Configuration
public class CreditKafkaConfiguration {
    @Bean
    public KafkaTemplate<String, CreditDecisionEvent> creditKafkaTemplate(
            @Value("${spring.kafka.bootstrap-servers:localhost:9092}") String bootstrapServers,
            @Value("${spring.kafka.producer.properties[max.block.ms]:1000}") int maxBlockMs) {
        Map<String, Object> producerProperties = new HashMap<>();
        producerProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        producerProperties.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, maxBlockMs);
        ProducerFactory<String, CreditDecisionEvent> producerFactory = new DefaultKafkaProducerFactory<>(
                producerProperties, new StringSerializer(), new JacksonJsonSerializer<>());
        return new KafkaTemplate<>(producerFactory);
    }
}
