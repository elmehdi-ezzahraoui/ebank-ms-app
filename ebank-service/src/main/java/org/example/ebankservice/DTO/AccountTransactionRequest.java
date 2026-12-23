package org.example.ebankservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

public record AccountTransactionRequest(
        @NotBlank String type,
        @DecimalMin(value = "0.01") double amount) {}
