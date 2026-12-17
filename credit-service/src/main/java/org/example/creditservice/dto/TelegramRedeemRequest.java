package org.example.creditservice.dto;

import jakarta.validation.constraints.NotBlank;

public record TelegramRedeemRequest(@NotBlank String code, @NotBlank String chatId) {}
