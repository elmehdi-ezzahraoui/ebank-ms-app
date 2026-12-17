package org.example.creditservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreditApplicationRequest(
        @NotNull @DecimalMin(value = "1.00") @DecimalMax(value = "10000000.00") BigDecimal amount,
        @Min(1) @Max(360) int durationMonths) {}
