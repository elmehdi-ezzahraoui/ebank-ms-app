package org.example.ebankservice.dto;

import java.time.Instant;

public record AccountTransactionEvent(
        String id, String accountId, String type, double amount, double balanceAfter, Instant occurredAt) {}
