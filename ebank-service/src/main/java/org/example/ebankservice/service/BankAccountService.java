package org.example.ebankservice.service;

import org.example.ebankservice.DTO.BankAccountRequestDTO;
import org.example.ebankservice.DTO.BankAccountResponseDTO;
import org.example.ebankservice.dto.AccountTransactionEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface BankAccountService {
    BankAccountResponseDTO addAccount(BankAccountRequestDTO requestDTO);
    BankAccountResponseDTO getAccountById(String id);
    List<BankAccountResponseDTO> getAllAccounts();
    List<BankAccountResponseDTO> getAccountsByCustomerId(Long customerId);
    BankAccountResponseDTO updateAccount(String id, BankAccountRequestDTO requestDTO);
    void deleteAccount(String id);
    AccountTransactionEvent transact(String accountId, String type, double amount);
    AccountTransactionEvent disburseCredit(String reference, String customerIdentity, BigDecimal amount);
    List<AccountTransactionEvent> listTransactions(String accountId, Instant start, Instant end);
    Long getCustomerIdForAccount(String accountId);
}