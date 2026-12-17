package org.example.creditservice.repository;

import org.example.creditservice.entity.TelegramIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramIdentityRepository extends JpaRepository<TelegramIdentity, String> {
    Optional<TelegramIdentity> findByCustomerId(String customerId);
}
