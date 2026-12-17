package org.example.authservice.controller;

import org.example.authservice.dto.LoginRequest;
import org.example.authservice.dto.ProvisionIdentityRequest;
import org.example.authservice.dto.TokenResponse;
import org.example.authservice.service.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {
    private final AuthenticationService authenticationService;
    private final String provisioningKey;

    public AuthenticationController(
            AuthenticationService authenticationService,
            @Value("${security.provisioning-key:}") String provisioningKey) {
        this.authenticationService = authenticationService;
        this.provisioningKey = provisioningKey;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authenticationService.login(request);
    }

    @PostMapping("/identities")
    @ResponseStatus(HttpStatus.CREATED)
    public void provision(
            @RequestHeader(value = "X-Provisioning-Key", required = false) String suppliedKey,
            @Valid @RequestBody ProvisionIdentityRequest request) {
        if (provisioningKey.isBlank() || suppliedKey == null
                || !MessageDigest.isEqual(
                        provisioningKey.getBytes(StandardCharsets.UTF_8),
                        suppliedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Identity provisioning is not authorized");
        }
        authenticationService.provision(request);
    }
}
