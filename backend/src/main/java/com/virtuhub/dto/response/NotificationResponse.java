package com.virtuhub.dto.response;

import com.virtuhub.model.entity.Notification;
import com.virtuhub.model.enums.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        boolean read,
        String reference,
        Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getMessage(),
                n.isReadFlag(),
                n.getReference(),
                n.getCreatedAt()
        );
    }
}