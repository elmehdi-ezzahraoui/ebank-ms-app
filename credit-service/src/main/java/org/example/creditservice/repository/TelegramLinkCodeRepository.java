package org.example.creditservice.repository;

import org.example.creditservice.entity.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {
    void deleteAllByCustomerId(String customerId);
}
