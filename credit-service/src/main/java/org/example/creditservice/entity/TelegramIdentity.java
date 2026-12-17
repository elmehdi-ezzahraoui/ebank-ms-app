package org.example.creditservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "telegram_identities")
public class TelegramIdentity {
    @Id
    private String chatId;

    @Column(nullable = false, unique = true)
    private String customerId;

    protected TelegramIdentity() {}

    public TelegramIdentity(String chatId, String customerId) {
        this.chatId = chatId;
        this.customerId = customerId;
    }

    public String getCustomerId() { return customerId; }
}
