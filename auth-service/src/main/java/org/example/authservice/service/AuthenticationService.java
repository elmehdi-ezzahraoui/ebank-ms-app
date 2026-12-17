package org.example.authservice.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.example.authservice.dto.LoginRequest;
import org.example.authservice.dto.ProvisionIdentityRequest;
import org.example.authservice.dto.TokenResponse;
import org.example.authservice.entity.BankIdentity;
import org.example.authservice.repository.BankIdentityRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthenticationService {
    private final BankIdentityRepository identities;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final EbankCustomerVerifier customerVerifier;
    private final long tokenLifetimeMinutes;

    public AuthenticationService(
            BankIdentityRepository identities,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            EbankCustomerVerifier customerVerifier,
            @Value("${security.jwt.lifetime-minutes:60}") long tokenLifetimeMinutes) {
        this.identities = identities;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.customerVerifier = customerVerifier;
        this.tokenLifetimeMinutes = tokenLifetimeMinutes;
    }

    @Transactional
    public void provision(ProvisionIdentityRequest request) {
        if (request.role().equals("CLIENT")) {
            customerVerifier.verifyCustomerExists(request.customerId());
        }
        if (identities.existsById(request.customerId()) || identities.findByUsername(request.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer or username already provisioned");
        }
        identities.save(new BankIdentity(request.customerId(), request.username(),
                passwordEncoder.encode(request.password()), request.role()));
    }

    public TokenResponse login(LoginRequest request) {
        BankIdentity identity = identities.findByUsername(request.username())
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        Instant now = Instant.now();
        Instant expiresAt = now.plus(tokenLifetimeMinutes, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ebank-auth-service")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(identity.getCustomerId())
                .claim("roles", java.util.List.of(identity.getRole()))
                .claim("username", identity.getUsername())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", expiresAt, identity.getCustomerId(), identity.getRole());
    }
}
