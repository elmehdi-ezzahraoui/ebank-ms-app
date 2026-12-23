package org.example.creditservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "credit_notifications")
public class CreditNotification {
    @Id
    private String eventId;
    @Column(nullable = false)
    private String customerId;
    @Column(nullable = false)
    private String reference;
    @Column(nullable = false)
    private String status;
    @Column(nullable = false)
    private String message;
    @Column(nullable = false)
    private Instant createdAt;

    protected CreditNotification() {}

    public CreditNotification(String eventId, String customerId, String reference, String status,
                              String message, Instant createdAt) {
        this.eventId = eventId;
        this.customerId = customerId;
        this.reference = reference;
        this.status = status;
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getEventId() { return eventId; }
    public String getCustomerId() { return customerId; }
    public String getReference() { return reference; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
