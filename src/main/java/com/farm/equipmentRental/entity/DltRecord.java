package com.farm.equipmentRental.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Persists metadata about messages that exhausted retries and landed in the DLT.
 * The raw message payload is NOT stored to avoid persisting sensitive content.
 * Only a sanitized summary is kept for diagnostic purposes.
 */
@Entity
@Table(
    name = "dlt_records",
    indexes = {
        @Index(name = "idx_dlt_records_status", columnList = "status"),
        @Index(name = "idx_dlt_records_created_at", columnList = "created_at DESC")
    }
)
@Getter
@Setter
public class DltRecord {

    public enum DltStatus { PENDING, REPLAYED, RESOLVED, FAILED_REPLAY }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Kafka topic the message was consumed from (e.g., "Email-Event.DLT"). */
    @Column(nullable = false, length = 200)
    private String topic;

    /**
     * Sanitized summary of the message — recipient email domain + subject only.
     * Never includes full email body, secrets, tokens, or PII.
     */
    @Column(length = 500)
    private String payloadSummary;

    /** Exception class name and safe message. */
    @Column(length = 500)
    private String exceptionSummary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DltStatus status = DltStatus.PENDING;

    /** Number of replay attempts made from the admin panel. */
    @Column(nullable = false)
    private int replayAttempts = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime replayedAt;

    /** Optional note added by admin when resolving manually. */
    @Column(length = 500)
    private String adminNote;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
