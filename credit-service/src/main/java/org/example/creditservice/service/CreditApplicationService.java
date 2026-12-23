package org.example.creditservice.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.example.creditservice.dto.CreditApplicationRequest;
import org.example.creditservice.dto.CreditApplicationResponse;
import org.example.creditservice.dto.CreditDecisionRequest;
import org.example.creditservice.dto.CreditDashboardStats;
import org.example.creditservice.dto.CreditNotificationResponse;
import org.example.creditservice.dto.TelegramConfirmationRequest;
import org.example.creditservice.dto.TelegramConfirmationResponse;
import org.example.creditservice.dto.TelegramRedeemRequest;
import org.example.creditservice.dto.CreditDisbursementRequest;
import org.example.creditservice.client.EbankDisbursementClient;
import org.example.creditservice.entity.CreditApplication;
import org.example.creditservice.entity.CreditApplicationStatus;
import org.example.creditservice.entity.CreditNotification;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CreditApplicationService {
    private static final Logger logger = LoggerFactory.getLogger(CreditApplicationService.class);

    private final CreditApplicationRepository applications;
    private final TelegramLinkCodeRepository linkCodes;
    private final TelegramIdentityRepository telegramIdentities;
    private final TelegramConfirmationRepository confirmations;
    private final CreditEventProducer creditEventProducer;
    private final CreditNotificationRepository notifications;
    private final EbankDisbursementClient ebankDisbursementClient;

    public CreditApplicationService(
            CreditApplicationRepository applications,
            TelegramLinkCodeRepository linkCodes,
            TelegramIdentityRepository telegramIdentities,
            TelegramConfirmationRepository confirmations,
            CreditEventProducer creditEventProducer,
            CreditNotificationRepository notifications,
            EbankDisbursementClient ebankDisbursementClient) {
        this.applications = applications;
        this.linkCodes = linkCodes;
        this.telegramIdentities = telegramIdentities;
        this.confirmations = confirmations;
        this.creditEventProducer = creditEventProducer;
        this.notifications = notifications;
        this.ebankDisbursementClient = ebankDisbursementClient;
    }

    @Transactional
    public CreditApplicationResponse create(String customerId, CreditApplicationRequest request, String channel) {
        CreditApplication application = new CreditApplication(
                newReference(), customerId, request.amount(), request.durationMonths(), channel);
        return CreditApplicationResponse.from(applications.save(application));
    }

    @Transactional(readOnly = true)
    public List<CreditApplicationResponse> listForCustomer(String customerId) {
        return applications.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(CreditApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CreditApplicationResponse> listAll() {
        return applications.findAllByOrderByCreatedAtDesc().stream()
                .map(CreditApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CreditApplicationResponse> listPending() {
        return applications.findAllByStatusOrderByCreatedAtAsc(CreditApplicationStatus.PENDING).stream()
                .map(CreditApplicationResponse::from).toList();
    }

    @Transactional
    public CreditApplicationResponse decide(String reference, CreditDecisionRequest request, String authorization) {
        CreditApplication application = applications.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit application not found"));
        if (request.accepted()) {
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Advisor token is required for disbursement");
            }
            ebankDisbursementClient.disburse(authorization, new CreditDisbursementRequest(
                    application.getReference(), application.getCustomerId(), application.getAmount()));
        }
        try {
            application.decide(request.accepted(), request.reason().trim());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        CreditApplicationResponse response = CreditApplicationResponse.from(application);
        creditEventProducer.publish(new CreditDecisionEvent(
                application.getReference(), application.getCustomerId(),
                request.accepted(), application.getDecisionReason()));
        String status = application.getStatus().label();
        String eventId = application.getReference() + ":" + application.getStatus().name();
        notifications.findById(eventId).orElseGet(() -> notifications.save(new CreditNotification(
                eventId, application.getCustomerId(), application.getReference(), status,
                request.accepted()
                        ? "Votre demande " + application.getReference()
                                + " a été acceptée et son montant versé sur votre compte courant en EUR."
                        : "Votre demande " + application.getReference() + " a été refusée.",
                application.getDecidedAt())));
        return response;
    }

    @Transactional(readOnly = true)
    public List<CreditNotificationResponse> notificationsForCustomer(String customerId) {
        return notifications.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(CreditNotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CreditDashboardStats dashboard(Instant from, Instant to) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid dashboard period");
        }
        List<CreditApplication> periodApplications = applications.findAllByOrderByCreatedAtDesc().stream()
                .filter(application -> !application.getCreatedAt().isBefore(from)
                        && application.getCreatedAt().isBefore(to))
                .toList();
        List<CreditApplication> decided = periodApplications.stream()
                .filter(application -> application.getDecidedAt() != null).toList();
        double averageHours = decided.isEmpty() ? 0 : decided.stream()
                .mapToLong(application -> Duration.between(application.getCreatedAt(), application.getDecidedAt()).toSeconds())
                .average().orElse(0) / 3600.0;
        return new CreditDashboardStats(from, to,
                periodApplications.stream().filter(app -> app.getStatus() == CreditApplicationStatus.PENDING).count(),
                periodApplications.stream().filter(app -> app.getStatus() == CreditApplicationStatus.ACCEPTED).count(),
                periodApplications.stream().filter(app -> app.getStatus() == CreditApplicationStatus.REFUSED).count(),
                averageHours,
                periodApplications.stream().filter(app -> app.getChannel().equalsIgnoreCase("ANGULAR")).count(),
                periodApplications.stream().filter(app -> !app.getChannel().equalsIgnoreCase("ANGULAR")).count());
    }

    @Transactional
    public TelegramLinkCode createLinkCode(String customerId) {
        linkCodes.deleteAllByCustomerId(customerId);
        TelegramLinkCode code = new TelegramLinkCode(UUID.randomUUID().toString(), customerId,
                Instant.now().plus(10, ChronoUnit.MINUTES));
        TelegramLinkCode savedCode = linkCodes.save(code);
        logger.info("Telegram link code created; fingerprint={}, expiresAt={}",
                codeFingerprint(savedCode.getCode()), savedCode.getExpiresAt());
        return savedCode;
    }

    @Transactional
    public void redeemLinkCode(TelegramRedeemRequest request) {
        TelegramLinkCode code = linkCodes.findById(request.code())
                .orElseThrow(() -> {
                    logger.warn("Telegram link code not found; fingerprint={}, outstandingCodes={}",
                            codeFingerprint(request.code()), linkCodes.count());
                    return new ResponseStatusException(HttpStatus.GONE, "Invalid or expired link code");
                });
        if (code.getExpiresAt().isBefore(Instant.now())) {
            linkCodes.delete(code);
            logger.warn("Telegram link code expired; fingerprint={}, expiresAt={}",
                    codeFingerprint(request.code()), code.getExpiresAt());
            throw new ResponseStatusException(HttpStatus.GONE, "Telegram link code has expired");
        }
        var existingChatIdentity = telegramIdentities.findById(request.chatId());
        if (existingChatIdentity.isPresent()) {
            if (existingChatIdentity.get().getCustomerId().equals(code.getCustomerId())) {
                linkCodes.delete(code);
                logger.info("Telegram link code redeemed for existing identity; fingerprint={}",
                        codeFingerprint(request.code()));
                return;
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This Telegram account is already linked");
        }
        if (telegramIdentities.findByCustomerId(code.getCustomerId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This E-Bank account already has a Telegram account");
        }
        telegramIdentities.save(new TelegramIdentity(request.chatId(), code.getCustomerId()));
        linkCodes.delete(code);
        logger.info("Telegram link code redeemed; fingerprint={}", codeFingerprint(request.code()));
    }

    private String codeFingerprint(String code) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 6);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    @Transactional
    public TelegramConfirmationResponse authorizeTelegramConfirmation(TelegramConfirmationRequest request) {
        TelegramIdentity identity = telegramIdentities.findById(request.chatId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Telegram account is not linked"));
        Instant expiresAt = Instant.now().plus(5, ChronoUnit.MINUTES);
        String token = UUID.randomUUID().toString();
        confirmations.save(new TelegramConfirmation(token, identity.getCustomerId(),
                request.amount(), request.durationMonths(), expiresAt));
        return new TelegramConfirmationResponse(token, expiresAt);
    }

    @Transactional(readOnly = true)
    public boolean isTelegramLinked(String chatId) {
        return telegramIdentities.existsById(chatId);
    }

    @Transactional(readOnly = true)
    public Optional<String> findTelegramChatId(String customerId) {
        return telegramIdentities.findChatIdByCustomerId(customerId);
    }

    @Transactional
    public CreditApplicationResponse submitConfirmedTelegramApplication(String token) {
        TelegramConfirmation confirmation = confirmations.findByIdForUpdate(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Confirmation token not found"));
        if (confirmation.getApplicationReference() != null) {
            return CreditApplicationResponse.from(applications.findById(confirmation.getApplicationReference())
                    .orElseThrow(() -> new IllegalStateException("Confirmed application is missing")));
        }
        if (confirmation.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Telegram confirmation has expired");
        }
        CreditApplication application = applications.save(new CreditApplication(
                newReference(), confirmation.getCustomerId(), confirmation.getAmount(),
                confirmation.getDurationMonths(), "TELEGRAM"));
        confirmation.complete(application.getReference());
        return CreditApplicationResponse.from(application);
    }

    @Transactional(readOnly = true)
    public CreditApplicationResponse getTelegramApplication(String token) {
        TelegramConfirmation confirmation = confirmations.findById(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Confirmation token not found"));
        if (confirmation.getApplicationReference() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The MCP tool has not submitted this application");
        }
        return CreditApplicationResponse.from(applications.findById(confirmation.getApplicationReference())
                .orElseThrow(() -> new IllegalStateException("Confirmed application is missing")));
    }

    private String newReference() {
        return "CR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
}
