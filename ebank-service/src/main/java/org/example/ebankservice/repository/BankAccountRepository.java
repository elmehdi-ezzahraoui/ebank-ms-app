package org.example.ebankservice.repository;

import org.example.ebankservice.entity.BankAccount;
import org.example.ebankservice.enums.AccountType;
import org.example.ebankservice.enums.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BankAccountRepository extends JpaRepository<BankAccount, String> {
    List<BankAccount> findByCustomerId(Long customerId);
    Optional<BankAccount> findFirstByCustomerIdAndTypeAndCurrencyOrderByCreatedAtAscIdAsc(
            Long customerId, AccountType type, Currency currency);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from BankAccount account where account.id = :id")
    Optional<BankAccount> findByIdForUpdate(@Param("id") String id);
}