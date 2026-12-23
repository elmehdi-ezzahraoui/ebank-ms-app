package org.example.ebankservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "account_transactions")
public class AccountTransaction {
    @Id
    private String id;

    @Column(nullable = false)
    private String accountId;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private double amount;

    @Column(nullable = false)
    private double balanceAfter;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(unique = true)
    private String externalReference;

    protected AccountTransaction() {}

    public AccountTransaction(String id, String accountId, String type, double amount, double balanceAfter,
                              Instant occurredAt) {
        this(id, accountId, type, amount, balanceAfter, occurredAt, null);
    }

    public AccountTransaction(String id, String accountId, String type, double amount, double balanceAfter,
                              Instant occurredAt, String externalReference) {
        this.id = id;
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.occurredAt = occurredAt;
        this.externalReference = externalReference;
    }

    public String getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public double getBalanceAfter() { return balanceAfter; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getExternalReference() { return externalReference; }
}
