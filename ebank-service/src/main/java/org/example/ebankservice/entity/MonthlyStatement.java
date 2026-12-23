package org.example.ebankservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.YearMonth;

@Entity
@Table(name = "monthly_statements",
        uniqueConstraints = @UniqueConstraint(name = "uk_statement_account_period", columnNames = {"account_id", "period"}))
public class MonthlyStatement {
    @Id
    private String id;
    @Column(name = "account_id", nullable = false)
    private String accountId;
    @Column(nullable = false, length = 7)
    private String period;
    @Column(nullable = false)
    private double openingBalance;
    @Column(nullable = false)
    private double closingBalance;
    @Column(nullable = false)
    private double totalDebits;
    @Column(nullable = false)
    private double totalCredits;
    @Column(nullable = false)
    private Instant generatedAt;

    protected MonthlyStatement() {}

    public MonthlyStatement(String id, String accountId, YearMonth period, double openingBalance,
                            double closingBalance, double totalDebits, double totalCredits, Instant generatedAt) {
        this.id = id;
        this.accountId = accountId;
        this.period = period.toString();
        this.openingBalance = openingBalance;
        this.closingBalance = closingBalance;
        this.totalDebits = totalDebits;
        this.totalCredits = totalCredits;
        this.generatedAt = generatedAt;
    }

    public String getId() { return id; }
    public String getAccountId() { return accountId; }
    public YearMonth getPeriod() { return YearMonth.parse(period); }
    public double getOpeningBalance() { return openingBalance; }
    public double getClosingBalance() { return closingBalance; }
    public double getTotalDebits() { return totalDebits; }
    public double getTotalCredits() { return totalCredits; }
    public Instant getGeneratedAt() { return generatedAt; }
}
