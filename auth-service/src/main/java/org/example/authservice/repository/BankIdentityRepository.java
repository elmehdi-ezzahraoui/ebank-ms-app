package org.example.authservice.repository;

import org.example.authservice.entity.BankIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankIdentityRepository extends JpaRepository<BankIdentity, String> {
    Optional<BankIdentity> findByUsername(String username);
}
