package org.example.creditservice.controller;

import java.util.List;
import java.time.Instant;

import org.example.creditservice.dto.CreditApplicationRequest;
import org.example.creditservice.dto.CreditApplicationResponse;
import org.example.creditservice.dto.CreditDecisionRequest;
import org.example.creditservice.dto.CreditDashboardStats;
import org.example.creditservice.dto.CreditNotificationResponse;
import org.example.creditservice.service.CreditApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/credit-applications")
public class CreditApplicationController {
    private final CreditApplicationService service;

    public CreditApplicationController(CreditApplicationService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public CreditDashboardStats dashboard(
            JwtAuthenticationToken authentication,
            @RequestParam Instant from,
            @RequestParam Instant to) {
        requireAdvisor(authentication);
        return service.dashboard(from, to);
    }

    @GetMapping("/notifications")
    public List<CreditNotificationResponse> notifications(JwtAuthenticationToken authentication) {
        requireClient(authentication);
        return service.notificationsForCustomer(customerId(authentication));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditApplicationResponse create(
            JwtAuthenticationToken authentication,
            @Valid @RequestBody CreditApplicationRequest request) {
        requireClient(authentication);
            return service.create(customerId(authentication), request, "ANGULAR");
    }

    @GetMapping("/mine")
    public List<CreditApplicationResponse> mine(JwtAuthenticationToken authentication) {
        requireClient(authentication);
        return service.listForCustomer(customerId(authentication));
    }

    @GetMapping
    public List<CreditApplicationResponse> all(JwtAuthenticationToken authentication) {
        requireAdvisor(authentication);
        return service.listAll();
    }

    @GetMapping("/pending")
    public List<CreditApplicationResponse> pending(JwtAuthenticationToken authentication) {
        requireAdvisor(authentication);
        return service.listPending();
    }

    @PostMapping("/{reference}/decision")
    public CreditApplicationResponse decide(
            JwtAuthenticationToken authentication,
            @PathVariable String reference,
            @Valid @RequestBody CreditDecisionRequest request) {
        requireAdvisor(authentication);
            return service.decide(reference, request, "Bearer " + authentication.getToken().getTokenValue());
    }

    private void requireAdvisor(JwtAuthenticationToken authentication) {
        if (!authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADVISOR"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Advisor role required");
        }
    }

    private void requireClient(JwtAuthenticationToken authentication) {
        if (!authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_CLIENT"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Client role required");
        }
    }

    private String customerId(JwtAuthenticationToken authentication) {
        String customerId = authentication.getToken().getClaimAsString("customerId");
        if (customerId == null || customerId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "customerId claim required");
        }
        return customerId;
    }
}
