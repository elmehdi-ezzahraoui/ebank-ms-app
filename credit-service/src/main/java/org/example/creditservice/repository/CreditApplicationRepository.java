package org.example.creditservice.repository;

import org.example.creditservice.entity.CreditApplication;
import org.example.creditservice.entity.CreditApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface CreditApplicationRepository extends JpaRepository<CreditApplication, String> {
    List<CreditApplication> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);
    List<CreditApplication> findAllByOrderByCreatedAtDesc();
    Optional<CreditApplication> findByReferenceAndCustomerId(String reference, String customerId);
    List<CreditApplication> findAllByStatusOrderByCreatedAtAsc(CreditApplicationStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from CreditApplication application where application.reference = :reference")
    Optional<CreditApplication> findByReferenceForUpdate(@Param("reference") String reference);
}
