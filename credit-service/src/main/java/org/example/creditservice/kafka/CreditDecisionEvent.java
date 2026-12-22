package org.example.creditservice.kafka;

public record CreditDecisionEvent(String reference, String customerId, boolean accepted, String reason) {}
