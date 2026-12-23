package org.example.analytics.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TransactionTotalsTests {
    @Test
    void accumulatesCountsAndAmountsByOperationType() {
        TransactionTotals totals = new TransactionTotals(0, 0, 0, 0, 0)
                .add(new AccountTransactionEvent("1", "account-1", "DEBIT", 25.50, 74.50,
                        Instant.parse("2026-12-01T10:00:00Z")))
                .add(new AccountTransactionEvent("2", "account-1", "CREDIT", 100, 174.50,
                        Instant.parse("2026-12-02T10:00:00Z")));

        assertEquals(2, totals.operationCount());
        assertEquals(1, totals.debitCount());
        assertEquals(1, totals.creditCount());
        assertEquals(25.50, totals.totalDebits());
        assertEquals(100, totals.totalCredits());
    }
}
