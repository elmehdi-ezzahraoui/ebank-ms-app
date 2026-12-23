package org.example.ebankservice.repository;

import org.example.ebankservice.entity.AccountTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, String> {
    Optional<AccountTransaction> findByExternalReference(String externalReference);

    List<AccountTransaction> findAllByAccountIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtAsc(
            String accountId, Instant start, Instant end);
}
