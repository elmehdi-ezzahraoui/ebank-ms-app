package org.example.ebankservice.service;

import org.example.ebankservice.dto.AccountTransactionEvent;
import org.example.ebankservice.dto.MonthlyStatementResponse;
import org.example.ebankservice.entity.MonthlyStatement;
import org.example.ebankservice.repository.AccountTransactionRepository;
import org.example.ebankservice.repository.BankAccountRepository;
import org.example.ebankservice.repository.MonthlyStatementRepository;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class MonthlyStatementService {
    private final JobLauncher jobLauncher;
    private final Job monthlyStatementJob;
    private final BankAccountRepository accounts;
    private final AccountTransactionRepository transactions;
    private final MonthlyStatementRepository statements;

    public MonthlyStatementService(JobLauncher jobLauncher, Job monthlyStatementJob, BankAccountRepository accounts,
                                   AccountTransactionRepository transactions, MonthlyStatementRepository statements) {
        this.jobLauncher = jobLauncher;
        this.monthlyStatementJob = monthlyStatementJob;
        this.accounts = accounts;
        this.transactions = transactions;
        this.statements = statements;
    }

    public MonthlyStatementResponse getOrGenerate(String accountId, YearMonth period) {
        if (!accounts.existsById(accountId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found");
        }
        MonthlyStatement existing = statements.findByAccountIdAndPeriod(accountId, period).orElse(null);
        if (existing == null) {
            List<?> operations = transactions
                    .findAllByAccountIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtAsc(
                            accountId, period.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                            period.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant());
            if (operations.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No transactions for the requested month");
            }
            try {
                jobLauncher.run(monthlyStatementJob, new JobParametersBuilder()
                        .addString("accountId", accountId)
                        .addString("period", period.toString())
                        .addLong("run.id", System.nanoTime())
                        .toJobParameters());
            } catch (Exception exception) {
                throw new IllegalStateException("Monthly statement job failed", exception);
            }
            existing = statements.findByAccountIdAndPeriod(accountId, period)
                    .orElseThrow(() -> new IllegalStateException("Completed batch job did not persist a statement"));
        }
        List<AccountTransactionEvent> operationEvents = transactions
                .findAllByAccountIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtAsc(
                        accountId, period.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                        period.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant()).stream()
                .map(tx -> new AccountTransactionEvent(tx.getId(), tx.getAccountId(), tx.getType(),
                        tx.getAmount(), tx.getBalanceAfter(), tx.getOccurredAt()))
                .toList();
        return MonthlyStatementResponse.from(existing, operationEvents);
    }
}
