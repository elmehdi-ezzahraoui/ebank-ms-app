package org.example.ebankservice.service;

import org.example.ebankservice.DTO.BankAccountRequestDTO;
import org.example.ebankservice.DTO.BankAccountResponseDTO;
import org.example.ebankservice.config.BankCustomerIdentityResolver;
import org.example.ebankservice.entity.BankAccount;
import org.example.ebankservice.entity.AccountTransaction;
import org.example.ebankservice.dto.AccountTransactionEvent;
import org.example.ebankservice.enums.AccountType;
import org.example.ebankservice.enums.Currency;
import org.example.ebankservice.repository.AccountTransactionRepository;
import org.example.ebankservice.feign.CustomerRestClient;
import org.example.ebankservice.mappers.BankAccountMapper;
import org.example.ebankservice.model.Customer;
import org.example.ebankservice.repository.BankAccountRepository;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;
import java.time.Instant;
import java.util.UUID;
import java.math.BigDecimal;

@Service
@Transactional

public class BankAccountServiceImpl implements BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final BankAccountMapper bankAccountMapper;
    private final CustomerRestClient customerRestClient;
    private final AccountTransactionRepository transactionRepository;
    private final AccountTransactionPublisher transactionPublisher;
    private final BankCustomerIdentityResolver customerIdentityResolver;

    public BankAccountServiceImpl(BankAccountRepository bankAccountRepository, BankAccountMapper bankAccountMapper,
                                  CustomerRestClient customerRestClient,
                                  AccountTransactionRepository transactionRepository,
                                  AccountTransactionPublisher transactionPublisher,
                                  BankCustomerIdentityResolver customerIdentityResolver) {
        this.bankAccountRepository = bankAccountRepository;
        this.bankAccountMapper = bankAccountMapper;
        this.customerRestClient = customerRestClient;
        this.transactionRepository = transactionRepository;
        this.transactionPublisher = transactionPublisher;
        this.customerIdentityResolver = customerIdentityResolver;
    }

    @Override
    @McpTool(description = "Add a new bank account")
    public BankAccountResponseDTO addAccount(BankAccountRequestDTO requestDTO) {
        try{
            customerRestClient.getCustomerById(String.valueOf(requestDTO.getCustomerId()));
            BankAccount bankAccount = bankAccountMapper.toEntity(requestDTO);
            BankAccount savedAccount = bankAccountRepository.save(bankAccount);
            return bankAccountMapper.toDTO(savedAccount);
        } catch (Exception e) {
            throw new RuntimeException("Le client avec l'ID " + requestDTO.getCustomerId() + " n'existe pas.");
        }

    }

    @Override
    @McpTool(description = "Get a bank account by its ID")
    @Transactional(readOnly = true)
    public BankAccountResponseDTO getAccountById(@McpToolParam(description = "ID of the bank account to retrieve") String id) {
        BankAccount bankAccount = bankAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Compte non trouvé avec l'id : " + id));
        bankAccount.setCustomer(
                customerRestClient.getCustomerById(String.valueOf(bankAccount.getCustomerId())));
        return bankAccountMapper.toDTO(bankAccount);
    }

    @Override
    @Transactional(readOnly = true)
    @McpTool(description = "Get all bank accounts")
    public List<BankAccountResponseDTO> getAllAccounts() {
        return bankAccountRepository.findAll().stream()
                .map(bankAccountMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @McpTool(description = "Get bank accounts by customer ID")
    public List<BankAccountResponseDTO> getAccountsByCustomerId(@McpToolParam(description = "ID of the customer") Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId).stream()
                .map(bankAccountMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @McpTool(description = "Update a bank account")
    public BankAccountResponseDTO updateAccount(@McpToolParam(description = "ID of the bank account to update") String id
            , @McpToolParam(description = "Updated bank account details") BankAccountRequestDTO requestDTO) {
        BankAccount bankAccount = bankAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Compte non trouvé avec l'id : " + id));

        if (requestDTO.getBalance() != null) bankAccount.setBalance(requestDTO.getBalance());
        if (requestDTO.getCurrency() != null) bankAccount.setCurrency(requestDTO.getCurrency());
        if (requestDTO.getType() != null) bankAccount.setType(requestDTO.getType());

        BankAccount updatedAccount = bankAccountRepository.save(bankAccount);
        return bankAccountMapper.toDTO(updatedAccount);
    }

    @Override
    @McpTool(description = "Delete a bank account")
    public void deleteAccount(@McpToolParam(description = "ID of the bank account to delete") String id) {
        if (!bankAccountRepository.existsById(id)) {
            throw new RuntimeException("Compte non trouvé avec l'id : " + id);
        }
        bankAccountRepository.deleteById(id);
    }

    @Override
    public AccountTransactionEvent transact(String accountId, String type, double amount) {
        return transact(accountId, type, amount, null);
    }

    @Override
    public AccountTransactionEvent disburseCredit(String reference, String customerIdentity, BigDecimal amount) {
        if (reference == null || reference.isBlank() || amount == null || amount.signum() <= 0
                || !Double.isFinite(amount.doubleValue())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid credit disbursement");
        }
        String externalReference = "CREDIT:" + reference;
        var existing = transactionRepository.findByExternalReference(externalReference);
        if (existing.isPresent()) return toEvent(existing.get());

        long customerId = customerIdentityResolver.resolveIdentity(customerIdentity);
        BankAccount selectedAccount = bankAccountRepository
                .findFirstByCustomerIdAndTypeAndCurrencyOrderByCreatedAtAscIdAsc(
                        customerId, AccountType.CURRENT_ACCOUNT, Currency.EUR)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No EUR current account exists for the credit applicant"));
        return transact(selectedAccount.getId(), "CREDIT", amount.doubleValue(), externalReference);
    }

    private AccountTransactionEvent transact(String accountId, String type, double amount, String externalReference) {
        String normalizedType = type == null ? "" : type.trim().toUpperCase();
        if (!normalizedType.equals("DEBIT") && !normalizedType.equals("CREDIT")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transaction type must be DEBIT or CREDIT");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transaction amount must be greater than zero");
        }
        BankAccount account = bankAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        if (externalReference != null) {
            var existing = transactionRepository.findByExternalReference(externalReference);
            if (existing.isPresent()) return toEvent(existing.get());
        }
        double previousBalance = account.getBalance() == null ? 0 : account.getBalance();
        double newBalance = normalizedType.equals("CREDIT") ? previousBalance + amount : previousBalance - amount;
        if (newBalance < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient funds");
        }
        account.setBalance(newBalance);
        String id = UUID.randomUUID().toString();
        Instant occurredAt = Instant.now();
        AccountTransaction transaction = transactionRepository.save(
                new AccountTransaction(id, accountId, normalizedType, amount, newBalance, occurredAt, externalReference));
        AccountTransactionEvent event = toEvent(transaction);
        transactionPublisher.publish(event);
        return event;
    }

    private AccountTransactionEvent toEvent(AccountTransaction transaction) {
        return new AccountTransactionEvent(
                transaction.getId(), transaction.getAccountId(), transaction.getType(),
                transaction.getAmount(), transaction.getBalanceAfter(), transaction.getOccurredAt());
    }

    @Transactional(readOnly = true)
    public List<AccountTransactionEvent> listTransactions(String accountId, Instant start, Instant end) {
        if (!bankAccountRepository.existsById(accountId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found");
        }
        return transactionRepository
                .findAllByAccountIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtAsc(
                        accountId, start, end).stream()
                .map(transaction -> new AccountTransactionEvent(
                        transaction.getId(), transaction.getAccountId(), transaction.getType(),
                        transaction.getAmount(), transaction.getBalanceAfter(), transaction.getOccurredAt()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Long getCustomerIdForAccount(String accountId) {
        return bankAccountRepository.findById(accountId)
                .map(BankAccount::getCustomerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }
}