package org.example.creditservice.dto;

import java.time.Instant;

public record CreditDashboardStats(
        Instant from, Instant to, long pending, long accepted, long refused,
        double averageDecisionHours, long angularApplications, long telegramMcpApplications) {}
