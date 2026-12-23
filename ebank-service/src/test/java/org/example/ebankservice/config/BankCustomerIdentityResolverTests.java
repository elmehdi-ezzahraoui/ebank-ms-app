package org.example.ebankservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BankCustomerIdentityResolverTests {
    @Test
    void resolvesTextIdentityUsingConfiguredMapping() {
        CustomerIdentityProperties properties = new CustomerIdentityProperties();
        properties.getIdentityMappings().put("mehdi", 1L);
        BankCustomerIdentityResolver resolver = new BankCustomerIdentityResolver(properties);

        assertEquals(1L, resolver.resolve(authentication("mehdi")));
    }

    @Test
    void acceptsNumericCustomerIdClaim() {
        BankCustomerIdentityResolver resolver = new BankCustomerIdentityResolver(new CustomerIdentityProperties());

        assertEquals(1L, resolver.resolve(authentication(1)));
        assertEquals(1L, resolver.resolve(authentication("1")));
    }

    @Test
    void rejectsUnmappedIdentity() {
        BankCustomerIdentityResolver resolver = new BankCustomerIdentityResolver(new CustomerIdentityProperties());

        assertThrows(ResponseStatusException.class, () -> resolver.resolve(authentication("unknown")));
    }

    private JwtAuthenticationToken authentication(Object customerId) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("test-user")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("customerId", customerId)
                .build();
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_CLIENT")));
    }
}
