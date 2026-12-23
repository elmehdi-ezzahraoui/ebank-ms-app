package org.example.creditservice.dto;

import java.math.BigDecimal;

public record CreditDisbursementRequest(String reference, String customerIdentity, BigDecimal amount) {}
