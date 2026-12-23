package org.example.ebankservice.controller;

import jakarta.validation.Valid;
import org.example.ebankservice.DTO.CreditDisbursementRequest;
import org.example.ebankservice.config.AccountAccessValidator;
import org.example.ebankservice.dto.AccountTransactionEvent;
import org.example.ebankservice.service.BankAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/credit-disbursements")
public class CreditDisbursementController {
    private final BankAccountService accounts;
    private final AccountAccessValidator accessValidator;

    public CreditDisbursementController(BankAccountService accounts, AccountAccessValidator accessValidator) {
        this.accounts = accounts;
        this.accessValidator = accessValidator;
    }

    @PostMapping
    public AccountTransactionEvent disburse(
            JwtAuthenticationToken authentication,
            @Valid @RequestBody CreditDisbursementRequest request) {
        accessValidator.requireAdvisor(authentication);
        return accounts.disburseCredit(request.reference(), request.customerIdentity(), request.amount());
    }
}
