package org.example.creditservice.repository;

import org.example.creditservice.entity.TelegramIdentity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TelegramIdentityRepository extends JpaRepository<TelegramIdentity, String> {
    Optional<TelegramIdentity> findByCustomerId(String customerId);

    @Query("select identity.chatId from TelegramIdentity identity where identity.customerId = :customerId")
    Optional<String> findChatIdByCustomerId(@Param("customerId") String customerId);
}
