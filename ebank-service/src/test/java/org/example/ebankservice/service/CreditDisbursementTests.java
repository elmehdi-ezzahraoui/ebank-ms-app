package org.example.ebankservice.service;

import org.example.ebankservice.config.BankCustomerIdentityResolver;
import org.example.ebankservice.dto.AccountTransactionEvent;
import org.example.ebankservice.entity.AccountTransaction;
import org.example.ebankservice.entity.BankAccount;
import org.example.ebankservice.enums.AccountType;
import org.example.ebankservice.enums.Currency;
import org.example.ebankservice.feign.CustomerRestClient;
import org.example.ebankservice.mappers.BankAccountMapper;
import org.example.ebankservice.repository.AccountTransactionRepository;
import org.example.ebankservice.repository.BankAccountRepository;
import org.example.ebankservice.service.AccountTransactionPublisher;
import org.example.ebankservice.service.BankAccountServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditDisbursementTests {
    @Test
    void creditsPrimaryEurCurrentAccountOnlyOnceForTheSameLoanReference() {
        BankAccountRepository accounts = mock(BankAccountRepository.class);
        BankAccountMapper mapper = mock(BankAccountMapper.class);
        CustomerRestClient customerClient = mock(CustomerRestClient.class);
        AccountTransactionRepository transactions = mock(AccountTransactionRepository.class);
        AccountTransactionPublisher publisher = mock(AccountTransactionPublisher.class);
        BankCustomerIdentityResolver identityResolver = mock(BankCustomerIdentityResolver.class);
        BankAccount account = BankAccount.builder()
                .id("primary-eur-current")
                .customerId(1L)
                .type(AccountType.CURRENT_ACCOUNT)
                .currency(Currency.EUR)
                .balance(1000.0)
                .createdAt(new Date())
                .build();
        when(identityResolver.resolveIdentity("mehdi")).thenReturn(1L);
        when(accounts.findFirstByCustomerIdAndTypeAndCurrencyOrderByCreatedAtAscIdAsc(
                1L, AccountType.CURRENT_ACCOUNT, Currency.EUR)).thenReturn(Optional.of(account));
        when(accounts.findByIdForUpdate(account.getId())).thenReturn(Optional.of(account));
        AtomicReference<AccountTransaction> persistedTransaction = new AtomicReference<>();
        when(transactions.findByExternalReference("CREDIT:CR-TEST"))
                .thenAnswer(invocation -> Optional.ofNullable(persistedTransaction.get()));
        when(transactions.save(any(AccountTransaction.class))).thenAnswer(invocation -> {
            AccountTransaction transaction = invocation.getArgument(0);
            persistedTransaction.set(transaction);
            return transaction;
        });

        BankAccountServiceImpl service = new BankAccountServiceImpl(
                accounts, mapper, customerClient, transactions, publisher, identityResolver);

        var first = service.disburseCredit("CR-TEST", "mehdi", new BigDecimal("2500.00"));
        var retry = service.disburseCredit("CR-TEST", "mehdi", new BigDecimal("2500.00"));

        assertEquals(account.getId(), first.accountId());
        assertEquals(first.id(), retry.id());
        assertEquals(3500, account.getBalance());
        verify(transactions, times(1)).save(any(AccountTransaction.class));
        verify(publisher, times(1)).publish(any(AccountTransactionEvent.class));
    }
}
