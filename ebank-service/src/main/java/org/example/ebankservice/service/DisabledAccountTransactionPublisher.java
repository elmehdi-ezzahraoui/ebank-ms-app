package org.example.ebankservice.service;

import org.example.ebankservice.dto.AccountTransactionEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class DisabledAccountTransactionPublisher implements AccountTransactionPublisher {
    @Override
    public void publish(AccountTransactionEvent event) {}
}
