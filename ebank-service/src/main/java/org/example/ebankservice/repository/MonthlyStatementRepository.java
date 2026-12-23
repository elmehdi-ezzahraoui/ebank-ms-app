package org.example.ebankservice.repository;

import org.example.ebankservice.entity.MonthlyStatement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.YearMonth;
import java.util.Optional;

public interface MonthlyStatementRepository extends JpaRepository<MonthlyStatement, String> {
    Optional<MonthlyStatement> findByAccountIdAndPeriod(String accountId, String period);

    default Optional<MonthlyStatement> findByAccountIdAndPeriod(String accountId, YearMonth period) {
        return findByAccountIdAndPeriod(accountId, period.toString());
    }
}
