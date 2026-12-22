package org.example.ebankbot.kafka;

public record CreditDecisionEvent(String reference, String customerId, boolean accepted, String reason) {}
