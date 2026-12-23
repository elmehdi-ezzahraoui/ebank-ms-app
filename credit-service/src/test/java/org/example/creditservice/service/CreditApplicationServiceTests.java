package org.example.creditservice.service;

import org.example.creditservice.dto.CreditApplicationRequest;
import org.example.creditservice.dto.CreditDecisionRequest;
import org.example.creditservice.dto.TelegramConfirmationRequest;
import org.example.creditservice.dto.TelegramRedeemRequest;
import org.example.creditservice.client.EbankDisbursementClient;
import org.example.creditservice.entity.CreditApplication;
import org.example.creditservice.entity.TelegramConfirmation;
import org.example.creditservice.entity.TelegramIdentity;
import org.example.creditservice.entity.TelegramLinkCode;
import org.example.creditservice.kafka.CreditDecisionEvent;
import org.example.creditservice.kafka.CreditEventProducer;
import org.example.creditservice.repository.CreditApplicationRepository;
import org.example.creditservice.repository.CreditNotificationRepository;
import org.example.creditservice.repository.TelegramConfirmationRepository;
import org.example.creditservice.repository.TelegramIdentityRepository;
import org.example.creditservice.repository.TelegramLinkCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditApplicationServiceTests {
    @Mock CreditApplicationRepository applications;
    @Mock TelegramLinkCodeRepository linkCodes;
    @Mock TelegramIdentityRepository telegramIdentities;
    @Mock TelegramConfirmationRepository confirmations;
    @Mock CreditEventProducer creditEventProducer;
    @Mock CreditNotificationRepository notifications;
    @Mock EbankDisbursementClient ebankDisbursementClient;
    private CreditApplicationService service;

    @BeforeEach
    void setUp() {
        service = new CreditApplicationService(
                applications, linkCodes, telegramIdentities, confirmations, creditEventProducer, notifications,
                ebankDisbursementClient);
    }

    @Test
    void angularSubmissionIsPendingAndGetsAReference() {
        when(applications.save(any(CreditApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create("customer-17", new CreditApplicationRequest(new BigDecimal("2500"), 24), "ANGULAR");

        assertTrue(response.reference().startsWith("CR-"));
        assertEquals("customer-17", response.customerId());
        assertEquals("En attente", response.status());
        assertEquals("ANGULAR", response.channel());
    }

    @Test
    void decisionRequiresReasonAndCannotBeChangedAfterward() {
        CreditApplication pending = new CreditApplication("CR-TEST", "customer-17",
                new BigDecimal("2500"), 24, "ANGULAR");
        when(applications.findByReferenceForUpdate("CR-TEST")).thenReturn(Optional.of(pending));

        var accepted = service.decide("CR-TEST", new CreditDecisionRequest(true, "Dossier complet"), "Bearer advisor-token");

        assertEquals("Acceptée", accepted.status());
        assertEquals("Dossier complet", accepted.decisionReason());
        assertNotNull(accepted.decidedAt());
        verify(ebankDisbursementClient).disburse(
                eq("Bearer advisor-token"),
                argThat(request -> request.reference().equals("CR-TEST")
                        && request.customerIdentity().equals("customer-17")
                        && request.amount().equals(new BigDecimal("2500"))));
        verify(creditEventProducer).publish(
                new CreditDecisionEvent("CR-TEST", "customer-17", true, "Dossier complet"));
        verify(notifications).save(argThat(notification ->
                notification.getEventId().equals("CR-TEST:ACCEPTED")
                        && notification.getCustomerId().equals("customer-17")));
        assertThrows(ResponseStatusException.class,
                () -> service.decide("CR-TEST", new CreditDecisionRequest(false, "Changement de décision"), "Bearer advisor-token"));
        verifyNoMoreInteractions(creditEventProducer);
    }

    @Test
    void refusedApplicationDoesNotDisburseMoney() {
        CreditApplication pending = new CreditApplication("CR-REFUSED", "customer-17",
                new BigDecimal("2500"), 24, "ANGULAR");
        when(applications.findByReferenceForUpdate("CR-REFUSED")).thenReturn(Optional.of(pending));
        when(notifications.findById("CR-REFUSED:REFUSED")).thenReturn(Optional.empty());
        when(notifications.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var refused = service.decide(
                "CR-REFUSED", new CreditDecisionRequest(false, "Dossier incomplet"), "Bearer advisor-token");

        assertEquals("Refusée", refused.status());
        verifyNoInteractions(ebankDisbursementClient);
    }

    @Test
    void telegramPreparationDoesNotCreateAnApplicationBeforeMcpConfirmation() {
        when(telegramIdentities.findById("telegram-42"))
                .thenReturn(Optional.of(new TelegramIdentity("telegram-42", "customer-17")));
        when(confirmations.save(any(TelegramConfirmation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.authorizeTelegramConfirmation(
                new TelegramConfirmationRequest("telegram-42", new BigDecimal("4100"), 36));

        assertNotNull(response.confirmationToken());
        assertTrue(response.expiresAt().isAfter(Instant.now()));
        verify(applications, never()).save(any(CreditApplication.class));
    }

    @Test
    void telegramMcpConfirmationCreatesOnlyTheBoundCustomerApplication() {
        TelegramConfirmation confirmation = new TelegramConfirmation("one-time-token", "customer-17",
                new BigDecimal("4100"), 36, Instant.now().plusSeconds(120));
        when(confirmations.findByIdForUpdate("one-time-token")).thenReturn(Optional.of(confirmation));
        when(applications.save(any(CreditApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.submitConfirmedTelegramApplication("one-time-token");

        assertEquals("customer-17", response.customerId());
        assertEquals("TELEGRAM", response.channel());
        assertEquals("En attente", response.status());
        assertNotNull(confirmation.getApplicationReference());
    }

    @Test
    void redeemingCodeForAlreadyLinkedChatAndCustomerIsIdempotent() {
        TelegramLinkCode code = new TelegramLinkCode("link-code", "customer-17", Instant.now().plusSeconds(120));
        when(linkCodes.findById("link-code")).thenReturn(Optional.of(code));
        when(telegramIdentities.findById("telegram-42"))
                .thenReturn(Optional.of(new TelegramIdentity("telegram-42", "customer-17")));

        assertDoesNotThrow(() -> service.redeemLinkCode(new TelegramRedeemRequest("link-code", "telegram-42")));

        verify(linkCodes).delete(code);
        verify(telegramIdentities, never()).save(any(TelegramIdentity.class));
        verify(telegramIdentities, never()).findByCustomerId(any());
    }

    @Test
    void redeemingCodeCannotReassignAnAlreadyLinkedTelegramChat() {
        TelegramLinkCode code = new TelegramLinkCode("link-code", "customer-18", Instant.now().plusSeconds(120));
        when(linkCodes.findById("link-code")).thenReturn(Optional.of(code));
        when(telegramIdentities.findById("telegram-42"))
                .thenReturn(Optional.of(new TelegramIdentity("telegram-42", "customer-17")));

        assertThrows(ResponseStatusException.class,
                () -> service.redeemLinkCode(new TelegramRedeemRequest("link-code", "telegram-42")));

        verify(telegramIdentities, never()).save(any(TelegramIdentity.class));
        verify(linkCodes, never()).delete(code);
    }
}
