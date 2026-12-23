package org.example.ebankservice.batch;

import org.example.ebankservice.entity.AccountTransaction;

import java.time.YearMonth;
import java.util.List;

public record MonthlyStatementInput(String accountId, YearMonth period, List<AccountTransaction> transactions) {}
