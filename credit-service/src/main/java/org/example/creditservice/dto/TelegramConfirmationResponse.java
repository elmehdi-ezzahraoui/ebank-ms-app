package org.example.creditservice.dto;

import java.time.Instant;

public record TelegramConfirmationResponse(String confirmationToken, Instant expiresAt) {}
