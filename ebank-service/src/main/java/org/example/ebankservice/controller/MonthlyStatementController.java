package org.example.ebankservice.controller;

import org.example.ebankservice.dto.MonthlyStatementResponse;
import org.example.ebankservice.DTO.BankAccountResponseDTO;
import org.example.ebankservice.config.AccountAccessValidator;
import org.example.ebankservice.config.BankCustomerIdentityResolver;
import org.example.ebankservice.service.BankAccountService;
import org.example.ebankservice.service.MonthlyStatementService;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/statements")
public class MonthlyStatementController {
    private final MonthlyStatementService service;
    private final AccountAccessValidator accessValidator;
    private final BankAccountService accounts;
    private final BankCustomerIdentityResolver customerIdentityResolver;

    public MonthlyStatementController(MonthlyStatementService service, AccountAccessValidator accessValidator,
                                      BankAccountService accounts,
                                      BankCustomerIdentityResolver customerIdentityResolver) {
        this.service = service;
        this.accessValidator = accessValidator;
        this.accounts = accounts;
        this.customerIdentityResolver = customerIdentityResolver;
    }

    @GetMapping("/accounts")
    public java.util.List<BankAccountResponseDTO> accounts(JwtAuthenticationToken authentication) {
        if (authentication == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (accessValidator.isAdvisor(authentication)) return accounts.getAllAccounts();
        return accounts.getAccountsByCustomerId(customerIdentityResolver.resolve(authentication));
    }

    @GetMapping("/{accountId}/{period}")
    public MonthlyStatementResponse get(JwtAuthenticationToken authentication, @PathVariable String accountId,
                                        @PathVariable YearMonth period) {
        accessValidator.requireAccess(authentication, accountId);
        return service.getOrGenerate(accountId, period);
    }

    @GetMapping(value = "/{accountId}/{period}/download", produces = "text/csv")
    public ResponseEntity<byte[]> download(JwtAuthenticationToken authentication, @PathVariable String accountId,
                                           @PathVariable YearMonth period) {
        accessValidator.requireAccess(authentication, accountId);
        MonthlyStatementResponse statement = service.getOrGenerate(accountId, period);
        StringBuilder csv = new StringBuilder(
                "Période,Compte,Date,Type,Montant,Solde après opération\n");
        for (var operation : statement.operations()) {
            csv.append(statement.period()).append(',')
                    .append(statement.accountId()).append(',')
                    .append(operation.occurredAt()).append(',')
                    .append(operation.type()).append(',')
                    .append(operation.amount()).append(',')
                    .append(operation.balanceAfter()).append('\n');
        }
        csv.append("\nSolde d'ouverture,,,,,").append(statement.openingBalance())
                .append("\nTotal débits,,,,,").append(statement.totalDebits())
                .append("\nTotal crédits,,,,,").append(statement.totalCredits())
                .append("\nSolde de clôture,,,,,").append(statement.closingBalance()).append('\n');
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"statement-" + period + ".csv\"")
                .contentType(new org.springframework.http.MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }
}
