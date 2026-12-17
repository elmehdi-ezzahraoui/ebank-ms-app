package org.example.creditservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "telegram_confirmations")
public class TelegramConfirmation {
    @Id
    private String token;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private int durationMonths;

    @Column(nullable = false)
    private Instant expiresAt;

    private String applicationReference;

    protected TelegramConfirmation() {}

    public TelegramConfirmation(String token, String customerId, BigDecimal amount, int durationMonths, Instant expiresAt) {
        this.token = token;
        this.customerId = customerId;
        this.amount = amount;
        this.durationMonths = durationMonths;
        this.expiresAt = expiresAt;
    }

    public void complete(String reference) {
        this.applicationReference = reference;
    }

    public String getCustomerId() { return customerId; }
    public BigDecimal getAmount() { return amount; }
    public int getDurationMonths() { return durationMonths; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getApplicationReference() { return applicationReference; }
}
