package org.example.creditservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "telegram_link_codes")
public class TelegramLinkCode {
    @Id
    private String code;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private Instant expiresAt;

    protected TelegramLinkCode() {}

    public TelegramLinkCode(String code, String customerId, Instant expiresAt) {
        this.code = code;
        this.customerId = customerId;
        this.expiresAt = expiresAt;
    }

    public String getCustomerId() { return customerId; }
    public String getCode() { return code; }
    public Instant getExpiresAt() { return expiresAt; }
}
