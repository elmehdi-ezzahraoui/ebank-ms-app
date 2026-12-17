package org.example.creditservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TelegramConfirmationRequest(
        @NotBlank String chatId,
        @NotNull @DecimalMin("1.00") @DecimalMax("10000000.00") BigDecimal amount,
        @Min(1) @Max(360) int durationMonths) {}
