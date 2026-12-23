package org.example.ebankservice.service;

import org.example.ebankservice.dto.AccountTransactionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaAccountTransactionPublisher implements AccountTransactionPublisher {
    private static final Logger logger = LoggerFactory.getLogger(KafkaAccountTransactionPublisher.class);
    private final KafkaTemplate<String, AccountTransactionEvent> kafkaTemplate;

    public KafkaAccountTransactionPublisher(KafkaTemplate<String, AccountTransactionEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publish(AccountTransactionEvent event) {
        kafkaTemplate.send("bank-transactions", event.accountId(), event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        logger.error("Could not publish bank transaction {}", event.id(), exception);
                    }
                });
    }
}
