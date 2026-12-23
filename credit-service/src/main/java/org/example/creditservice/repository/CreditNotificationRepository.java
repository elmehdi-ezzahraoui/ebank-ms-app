package org.example.creditservice.repository;

import org.example.creditservice.entity.CreditNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditNotificationRepository extends JpaRepository<CreditNotification, String> {
    List<CreditNotification> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);
}
