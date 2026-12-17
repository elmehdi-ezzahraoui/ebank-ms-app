package org.example.authservice.service;

import org.example.authservice.dto.ProvisionIdentityRequest;
import org.example.authservice.entity.BankIdentity;
import org.example.authservice.repository.BankIdentityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.BeforeEach;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTests {
    @Mock BankIdentityRepository identities;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtEncoder jwtEncoder;
    @Mock EbankCustomerVerifier customerVerifier;
    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService(identities, passwordEncoder, jwtEncoder, customerVerifier, 60);
    }

    @Test
    void provisioningStoresOnlyTheHashedPasswordAndVerifiedCustomerMapping() {
        when(identities.existsById("17")).thenReturn(false);
        when(identities.findByUsername("alice")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("long-enough-password")).thenReturn("bcrypt-hash");

        service.provision(new ProvisionIdentityRequest("17", "alice", "long-enough-password", "CLIENT"));

        ArgumentCaptor<BankIdentity> identity = ArgumentCaptor.forClass(BankIdentity.class);
        verify(identities).save(identity.capture());
        assertEquals("17", identity.getValue().getCustomerId());
        verify(customerVerifier).verifyCustomerExists("17");
        assertEquals("bcrypt-hash", identity.getValue().getPasswordHash());
        assertNotEquals("long-enough-password", identity.getValue().getPasswordHash());
    }

    @Test
    void duplicateCustomerCannotBeProvisionedAgain() {
        when(identities.existsById("17")).thenReturn(true);

        assertThrows(ResponseStatusException.class, () -> service.provision(
                new ProvisionIdentityRequest("17", "alice", "long-enough-password", "CLIENT")));
        verify(identities, never()).save(any());
    }
}
