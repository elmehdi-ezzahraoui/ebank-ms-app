package org.example.creditservice.controller;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

import org.example.creditservice.dto.TelegramConfirmationRequest;
import org.example.creditservice.dto.TelegramConfirmationResponse;
import org.example.creditservice.dto.TelegramRedeemRequest;
import org.example.creditservice.dto.CreditApplicationResponse;
import org.example.creditservice.entity.TelegramLinkCode;
import org.example.creditservice.service.CreditApplicationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@RestController
@RequestMapping("/api/telegram")
public class TelegramLinkController {
    private final CreditApplicationService service;
    private final String botApiKey;

    public TelegramLinkController(
            CreditApplicationService service,
            @Value("${security.telegram-bot-key:}") String botApiKey) {
        this.service = service;
        this.botApiKey = botApiKey;
    }

    @PostMapping("/link-codes")
    public LinkCodeResponse createLinkCode(JwtAuthenticationToken authentication) {
        if (!authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_CLIENT"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Client role required");
        }
        String customerId = authentication.getToken().getClaimAsString("customerId");
        if (customerId == null || customerId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "customerId claim required");
        }
        TelegramLinkCode code = service.createLinkCode(customerId);
        return new LinkCodeResponse(code.getCode(), code.getExpiresAt());
    }

    @PostMapping("/redeem")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void redeem(
            @RequestHeader(value = "X-Telegram-Bot-Key", required = false) String suppliedKey,
            @Valid @RequestBody TelegramRedeemRequest request) {
        requireBot(suppliedKey);
        service.redeemLinkCode(request);
    }

    @GetMapping("/linked/{chatId}")
    public boolean isLinked(
            @RequestHeader(value = "X-Telegram-Bot-Key", required = false) String suppliedKey,
            @PathVariable String chatId) {
        requireBot(suppliedKey);
        return service.isTelegramLinked(chatId);
    }

    @GetMapping("/chat/{customerId}")
    public ResponseEntity<String> getChatId(
            @RequestHeader(value = "X-Telegram-Bot-Key", required = false) String suppliedKey,
            @PathVariable String customerId) {
        requireBot(suppliedKey);
        return service.findTelegramChatId(customerId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/confirmations")
    public TelegramConfirmationResponse authorizeConfirmation(
            @RequestHeader(value = "X-Telegram-Bot-Key", required = false) String suppliedKey,
            @Valid @RequestBody TelegramConfirmationRequest request) {
        requireBot(suppliedKey);
        return service.authorizeTelegramConfirmation(request);
    }

    @GetMapping("/confirmations/{token}/application")
    public CreditApplicationResponse getConfirmedApplication(
            @RequestHeader(value = "X-Telegram-Bot-Key", required = false) String suppliedKey,
            @PathVariable String token) {
        requireBot(suppliedKey);
        return service.getTelegramApplication(token);
    }

    private void requireBot(String suppliedKey) {
        if (botApiKey.isBlank() || suppliedKey == null
                || !MessageDigest.isEqual(
                        botApiKey.getBytes(StandardCharsets.UTF_8),
                        suppliedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Telegram bot authentication failed");
        }
    }

    public record LinkCodeResponse(String code, Instant expiresAt) {}
}
