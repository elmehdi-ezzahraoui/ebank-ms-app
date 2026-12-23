package org.example.ebankservice.controller;

import jakarta.validation.Valid;
import org.example.ebankservice.DTO.BankAccountRequestDTO;
import org.example.ebankservice.DTO.BankAccountResponseDTO;
import org.example.ebankservice.dto.AccountTransactionEvent;
import org.example.ebankservice.dto.AccountTransactionRequest;
import org.example.ebankservice.config.AccountAccessValidator;
import org.example.ebankservice.service.BankAccountService;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.time.Instant;

@RestController
@RequestMapping("/api/accounts")
public class BankAccountController {

    private final BankAccountService bankAccountService;
    private final AccountAccessValidator accessValidator;

    public BankAccountController(BankAccountService bankAccountService, AccountAccessValidator accessValidator) {
        this.bankAccountService = bankAccountService;
        this.accessValidator = accessValidator;
    }

    @PostMapping
    public ResponseEntity<BankAccountResponseDTO> createAccount(@Valid @RequestBody BankAccountRequestDTO requestDTO) {
        return new ResponseEntity<>(bankAccountService.addAccount(requestDTO), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<BankAccountResponseDTO>> getAllAccounts() {
        return ResponseEntity.ok(bankAccountService.getAllAccounts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BankAccountResponseDTO> getAccountById(@PathVariable String id) {
        return ResponseEntity.ok(bankAccountService.getAccountById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<BankAccountResponseDTO>> getAccountsByCustomer(@PathVariable Long customerId) {
        return ResponseEntity.ok(bankAccountService.getAccountsByCustomerId(customerId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BankAccountResponseDTO> updateAccount(
            @PathVariable String id,
            @Valid @RequestBody BankAccountRequestDTO requestDTO) {
        return ResponseEntity.ok(bankAccountService.updateAccount(id, requestDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAccount(@PathVariable String id) {
        bankAccountService.deleteAccount(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/transactions")
    public ResponseEntity<AccountTransactionEvent> transact(
            JwtAuthenticationToken authentication, @PathVariable String id,
            @Valid @RequestBody AccountTransactionRequest request) {
        accessValidator.requireAccess(authentication, id);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bankAccountService.transact(id, request.type(), request.amount()));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<AccountTransactionEvent>> transactions(
            JwtAuthenticationToken authentication, @PathVariable String id,
            @RequestParam Instant start, @RequestParam Instant end) {
        accessValidator.requireAccess(authentication, id);
        if (!start.isBefore(end)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "start must be before end");
        }
        return ResponseEntity.ok(bankAccountService.listTransactions(id, start, end));
    }
}