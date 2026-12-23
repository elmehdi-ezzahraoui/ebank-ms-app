package org.example.ebankservice.config;

import org.example.ebankservice.service.BankAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class AccountAccessValidator {
    private final BankAccountService accounts;
    private final BankCustomerIdentityResolver customerIdentityResolver;

    public AccountAccessValidator(BankAccountService accounts, BankCustomerIdentityResolver customerIdentityResolver) {
        this.accounts = accounts;
        this.customerIdentityResolver = customerIdentityResolver;
    }

    public void requireAccess(JwtAuthenticationToken authentication, String accountId) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (isAdvisor(authentication)) return;
        long customerId = customerIdentityResolver.resolve(authentication);
        if (!Long.valueOf(customerId).equals(accounts.getCustomerIdForAccount(accountId))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account access denied");
        }
    }

    public boolean isAdvisor(JwtAuthenticationToken authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADVISOR"));
    }

    public void requireAdvisor(JwtAuthenticationToken authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (!isAdvisor(authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Advisor role required");
        }
    }
}
