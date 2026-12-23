package org.example.ebankservice.service;

import org.example.ebankservice.dto.AccountTransactionEvent;

public interface AccountTransactionPublisher {
    void publish(AccountTransactionEvent event);
}
