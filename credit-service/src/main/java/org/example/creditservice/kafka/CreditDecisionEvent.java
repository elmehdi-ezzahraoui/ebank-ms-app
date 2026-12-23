package org.example.creditservice.kafka;

public record CreditDecisionEvent(String reference, String customerId, boolean accepted, String reason) {
    public String eventId() {
        return reference + (accepted ? ":ACCEPTED" : ":REFUSED");
    }
}
