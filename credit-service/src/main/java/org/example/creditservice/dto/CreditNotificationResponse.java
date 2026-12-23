package org.example.creditservice.dto;

import org.example.creditservice.entity.CreditNotification;

import java.time.Instant;

public record CreditNotificationResponse(
        String eventId, String reference, String status, String message, Instant createdAt) {
    public static CreditNotificationResponse from(CreditNotification notification) {
        return new CreditNotificationResponse(notification.getEventId(), notification.getReference(),
                notification.getStatus(), notification.getMessage(), notification.getCreatedAt());
    }
}
