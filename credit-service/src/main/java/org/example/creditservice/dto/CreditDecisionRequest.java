package org.example.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreditDecisionRequest(@NotNull Boolean accepted, @NotBlank @Size(max = 500) String reason) {}
