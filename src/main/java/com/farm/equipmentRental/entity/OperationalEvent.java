package com.farm.equipmentRental.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Persistent operational event for admin monitoring.
 * Written asynchronously to avoid impacting the main request path.
 * Never contains passwords, tokens, secrets, or sensitive personal data.
 */
@Entity
@Table(
    name = "operational_events",
    indexes = {
        @Index(name = "idx_op_events_timestamp", columnList = "timestamp DESC"),
        @Index(name = "idx_op_events_severity", columnList = "severity"),
        @Index(name = "idx_op_events_component", columnList = "component")
    }
)
@Getter
@Setter
public class OperationalEvent {

    public enum Severity { INFO, WARN, ERROR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Severity severity;

    /** Source component (e.g., "BookingService", "EmailConsumer"). */
    @Column(length = 100)
    private String component;

    /** Business operation name (e.g., "createBooking", "dltHandled"). */
    @Column(length = 100)
    private String operation;

    /** Safe human-readable description — must not contain credentials or PII. */
    @Column(length = 2000)
    private String message;

    /** Optional correlation ID (request/trace). */
    @Column(length = 100)
    private String correlationId;

    /** Related entity ID (booking ID, equipment ID, etc.). */
    private Long relatedEntityId;

    /** Brief exception class and sanitized message (no stack trace in DB). */
    @Column(length = 500)
    private String exceptionSummary;

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
