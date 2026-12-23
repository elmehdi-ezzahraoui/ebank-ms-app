package org.example.ebankservice.batch;

import org.example.ebankservice.entity.AccountTransaction;
import org.example.ebankservice.entity.MonthlyStatement;
import org.example.ebankservice.repository.AccountTransactionRepository;
import org.example.ebankservice.repository.BankAccountRepository;
import org.example.ebankservice.repository.MonthlyStatementRepository;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Configuration
public class MonthlyStatementBatchConfiguration {
    @Bean
    Job monthlyStatementJob(JobRepository jobRepository, Step monthlyStatementStep) {
        return new JobBuilder("monthlyStatementJob", jobRepository)
                .start(monthlyStatementStep)
                .build();
    }

    @Bean
    Step monthlyStatementStep(
            JobRepository jobRepository, PlatformTransactionManager transactionManager,
            ItemReader<MonthlyStatementInput> monthlyStatementReader,
            ItemProcessor<MonthlyStatementInput, MonthlyStatement> monthlyStatementProcessor,
            ItemWriter<MonthlyStatement> monthlyStatementWriter) {
        return new StepBuilder("monthlyStatementStep", jobRepository)
                .<MonthlyStatementInput, MonthlyStatement>chunk(1, transactionManager)
                .reader(monthlyStatementReader)
                .processor(monthlyStatementProcessor)
                .writer(monthlyStatementWriter)
                .build();
    }

    @Bean
    @StepScope
    ItemReader<MonthlyStatementInput> monthlyStatementReader(
            @Value("#{jobParameters['accountId']}") String accountId,
            @Value("#{jobParameters['period']}") String period,
            AccountTransactionRepository transactions) {
        AtomicBoolean emitted = new AtomicBoolean();
        YearMonth yearMonth = YearMonth.parse(period);
        return () -> {
            if (emitted.getAndSet(true)) return null;
            List<AccountTransaction> operations = transactions
                    .findAllByAccountIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtAsc(
                            accountId, yearMonth.atDay(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant(),
                            yearMonth.plusMonths(1).atDay(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant());
            return operations.isEmpty() ? null : new MonthlyStatementInput(accountId, yearMonth, operations);
        };
    }

    @Bean
    ItemProcessor<MonthlyStatementInput, MonthlyStatement> monthlyStatementProcessor() {
        return input -> {
            List<AccountTransaction> operations = input.transactions();
            AccountTransaction first = operations.get(0);
            AccountTransaction last = operations.get(operations.size() - 1);
            double openingBalance = first.getBalanceAfter()
                    + (first.getType().equals("DEBIT") ? first.getAmount() : -first.getAmount());
            double debits = operations.stream().filter(tx -> tx.getType().equals("DEBIT"))
                    .mapToDouble(AccountTransaction::getAmount).sum();
            double credits = operations.stream().filter(tx -> tx.getType().equals("CREDIT"))
                    .mapToDouble(AccountTransaction::getAmount).sum();
            return new MonthlyStatement(UUID.randomUUID().toString(), input.accountId(), input.period(),
                    openingBalance, last.getBalanceAfter(), debits, credits, Instant.now());
        };
    }

    @Bean
    ItemWriter<MonthlyStatement> monthlyStatementWriter(
            MonthlyStatementRepository statements, BankAccountRepository accounts) {
        return chunk -> chunk.getItems().forEach(statement -> {
            accounts.findByIdForUpdate(statement.getAccountId())
                    .orElseThrow(() -> new IllegalArgumentException("Account not found: " + statement.getAccountId()));
            if (statements.findByAccountIdAndPeriod(statement.getAccountId(), statement.getPeriod()).isEmpty()) {
                statements.save(statement);
            }
        });
    }
}
