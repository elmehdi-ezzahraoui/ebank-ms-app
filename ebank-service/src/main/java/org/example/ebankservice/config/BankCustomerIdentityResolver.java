package org.example.ebankservice.config;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BankCustomerIdentityResolver {
    private final CustomerIdentityProperties properties;

    public BankCustomerIdentityResolver(CustomerIdentityProperties properties) {
        this.properties = properties;
    }

    public long resolve(JwtAuthenticationToken authentication) {
        if (authentication == null || authentication.getToken() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        boolean isClient = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CLIENT"));
        if (!isClient) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Client role required");
        }

        Object claim = authentication.getToken().getClaims().get("customerId");
        return resolveIdentity(claim == null ? null : String.valueOf(claim));
    }

    public long resolveIdentity(String identity) {
        if (identity != null) {
            identity = identity.trim();
        }
        if (identity != null) {
            try {
                long numericId = Long.parseLong(identity);
                if (numericId > 0) return numericId;
            } catch (NumberFormatException ignored) {
                // Non-numeric identities are resolved through explicit server-side mappings.
            }
        }
        Long customerId = identity == null || identity.isEmpty()
                ? null
                : properties.getIdentityMappings().get(identity);
        if (customerId == null || customerId <= 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No bank customer mapping is configured for the authenticated client identity");
        }
        return customerId;
    }
}
