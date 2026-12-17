package org.example.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProvisionIdentityRequest(
        @NotBlank @Size(max = 64) @Pattern(regexp = "\\d+") String customerId,
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(min = 12, max = 72) String password,
        @NotBlank @Pattern(regexp = "CLIENT|ADVISOR") String role) {}
