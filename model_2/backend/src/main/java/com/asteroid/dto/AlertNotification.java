package com.asteroid.dto;

import com.asteroid.model.AlertHistory;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO for WebSocket alert notifications.
 * Prevents LazyInitializationException by avoiding JPA entity serialization
 * outside of a Hibernate session.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertNotification {
    private UUID id;
    private String severity;
    private String title;
    private String message;
    private LocalDateTime createdAt;

    public static AlertNotification from(AlertHistory alert) {
        return new AlertNotification(
                alert.getId(),
                alert.getSeverity(),
                alert.getTitle(),
                alert.getMessage(),
                alert.getCreatedAt());
    }
}
