package org.example.authservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bank_identities")
public class BankIdentity {
    @Id
    @Column(nullable = false, unique = true)
    private String customerId;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String role;

    protected BankIdentity() {}

    public BankIdentity(String customerId, String username, String passwordHash, String role) {
        this.customerId = customerId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public String getCustomerId() { return customerId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
}
