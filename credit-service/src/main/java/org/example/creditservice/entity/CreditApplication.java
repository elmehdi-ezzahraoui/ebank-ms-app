package org.example.creditservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_applications")
public class CreditApplication {
    @Id
    private String reference;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditApplicationStatus status;

    @Column(length = 500)
    private String decisionReason;

    @Column(nullable = false)
    private String channel;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;

    protected CreditApplication() {}

    public CreditApplication(String reference, String customerId, BigDecimal amount, int durationMonths, String channel) {
        this.reference = reference;
        this.customerId = customerId;
        this.amount = amount;
        this.durationMonths = durationMonths;
        this.channel = channel;
        this.status = CreditApplicationStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void decide(boolean accepted, String reason) {
        if (status != CreditApplicationStatus.PENDING) {
            throw new IllegalStateException("A credit application can only be decided once");
        }
        this.status = accepted ? CreditApplicationStatus.ACCEPTED : CreditApplicationStatus.REFUSED;
        this.decisionReason = reason;
        this.decidedAt = Instant.now();
    }

    public String getReference() { return reference; }
    public String getCustomerId() { return customerId; }
    public BigDecimal getAmount() { return amount; }
    public int getDurationMonths() { return durationMonths; }
    public CreditApplicationStatus getStatus() { return status; }
    public String getDecisionReason() { return decisionReason; }
    public String getChannel() { return channel; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
}
