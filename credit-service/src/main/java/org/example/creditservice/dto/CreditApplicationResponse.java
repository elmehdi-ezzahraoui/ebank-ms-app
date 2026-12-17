package org.example.creditservice.dto;

import org.example.creditservice.entity.CreditApplication;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditApplicationResponse(
        String reference,
        String customerId,
        BigDecimal amount,
        int durationMonths,
        String status,
        String decisionReason,
        String channel,
        Instant createdAt,
        Instant decidedAt) {
    public static CreditApplicationResponse from(CreditApplication application) {
        return new CreditApplicationResponse(
                application.getReference(),
                application.getCustomerId(),
                application.getAmount(),
                application.getDurationMonths(),
                application.getStatus().label(),
                application.getDecisionReason(),
                application.getChannel(),
                application.getCreatedAt(),
                application.getDecidedAt());
    }
}
