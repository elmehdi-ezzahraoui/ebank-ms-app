package org.example.ebankservice.dto;

import org.example.ebankservice.entity.MonthlyStatement;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

public record MonthlyStatementResponse(
        String accountId, YearMonth period, double openingBalance, double closingBalance,
        double totalDebits, double totalCredits, Instant generatedAt, List<AccountTransactionEvent> operations) {
    public static MonthlyStatementResponse from(MonthlyStatement statement, List<AccountTransactionEvent> operations) {
        return new MonthlyStatementResponse(statement.getAccountId(), statement.getPeriod(),
                statement.getOpeningBalance(), statement.getClosingBalance(), statement.getTotalDebits(),
                statement.getTotalCredits(), statement.getGeneratedAt(), operations);
    }
}
