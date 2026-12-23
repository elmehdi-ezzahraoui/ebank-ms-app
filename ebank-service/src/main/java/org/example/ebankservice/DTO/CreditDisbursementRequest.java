package org.example.ebankservice.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreditDisbursementRequest(
        @NotBlank String reference,
        @NotBlank String customerIdentity,
        @NotNull @Positive BigDecimal amount) {
}
