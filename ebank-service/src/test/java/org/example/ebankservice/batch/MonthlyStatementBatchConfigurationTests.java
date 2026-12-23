package org.example.ebankservice.batch;

import org.example.ebankservice.entity.AccountTransaction;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MonthlyStatementBatchConfigurationTests {
    @Test
    void processorCalculatesOpeningClosingBalancesAndMonthlyTotals() throws Exception {
        var processor = new MonthlyStatementBatchConfiguration().monthlyStatementProcessor();
        var result = processor.process(new MonthlyStatementInput("account-1", YearMonth.of(2026, 12), List.of(
                new AccountTransaction("1", "account-1", "CREDIT", 100, 500, Instant.parse("2026-12-01T10:00:00Z")),
                new AccountTransaction("2", "account-1", "DEBIT", 40, 460, Instant.parse("2026-12-02T10:00:00Z")))));

        assertEquals(400, result.getOpeningBalance());
        assertEquals(460, result.getClosingBalance());
        assertEquals(40, result.getTotalDebits());
        assertEquals(100, result.getTotalCredits());
    }
}
