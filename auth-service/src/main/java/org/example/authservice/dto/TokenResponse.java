package org.example.authservice.dto;

import java.time.Instant;

public record TokenResponse(String accessToken, String tokenType, Instant expiresAt, String customerId, String role) {}
