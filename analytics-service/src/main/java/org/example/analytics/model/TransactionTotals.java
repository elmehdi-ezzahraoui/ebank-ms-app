package org.example.analytics.model;

public record TransactionTotals(long operationCount, long debitCount, long creditCount,
                                double totalDebits, double totalCredits) {
    public TransactionTotals add(AccountTransactionEvent event) {
        return event.type().equals("DEBIT")
                ? new TransactionTotals(operationCount + 1, debitCount + 1, creditCount,
                        totalDebits + event.amount(), totalCredits)
                : new TransactionTotals(operationCount + 1, debitCount, creditCount + 1,
                        totalDebits, totalCredits + event.amount());
    }
}
