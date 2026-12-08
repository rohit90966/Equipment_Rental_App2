package com.farm.equipmentRental.service;

import com.farm.equipmentRental.entity.OperationalEvent;
import com.farm.equipmentRental.entity.OperationalEvent.Severity;
import com.farm.equipmentRental.repository.OperationalEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes operational events to the database asynchronously.
 * Uses a separate transaction so failures here never roll back the caller's transaction.
 * Falls back silently to SLF4J if the database write fails to prevent recursive logging failures.
 */
@Service
public class OperationalEventService {

    private static final Logger log = LoggerFactory.getLogger(OperationalEventService.class);

    private final OperationalEventRepository repository;

    public OperationalEventService(OperationalEventRepository repository) {
        this.repository = repository;
    }

    @Async("loggingExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Severity severity, String component, String operation, String message) {
        record(severity, component, operation, message, null, null, null);
    }

    @Async("loggingExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            Severity severity,
            String component,
            String operation,
            String message,
            String correlationId,
            Long relatedEntityId,
            String exceptionSummary) {
        try {
            OperationalEvent event = new OperationalEvent();
            event.setSeverity(severity);
            event.setComponent(component);
            event.setOperation(operation);
            event.setMessage(message);
            event.setCorrelationId(correlationId);
            event.setRelatedEntityId(relatedEntityId);
            event.setExceptionSummary(exceptionSummary);
            repository.save(event);
        } catch (Exception e) {
            // Never let logging failures propagate — fall back to SLF4J
            log.error("[OperationalEventService] Failed to persist operational event: {}", e.getMessage());
        }
    }

    public void info(String component, String operation, String message) {
        record(Severity.INFO, component, operation, message);
    }

    public void info(String component, String operation, String message, Long relatedEntityId) {
        record(Severity.INFO, component, operation, message, null, relatedEntityId, null);
    }

    public void warn(String component, String operation, String message) {
        record(Severity.WARN, component, operation, message);
    }

    public void warn(String component, String operation, String message, Long relatedEntityId) {
        record(Severity.WARN, component, operation, message, null, relatedEntityId, null);
    }

    public void error(String component, String operation, String message, Exception ex) {
        String summary = ex != null
                ? ex.getClass().getSimpleName() + ": " + truncate(ex.getMessage(), 300)
                : null;
        record(Severity.ERROR, component, operation, message, null, null, summary);
    }

    public void error(String component, String operation, String message, Long relatedEntityId, Exception ex) {
        String summary = ex != null
                ? ex.getClass().getSimpleName() + ": " + truncate(ex.getMessage(), 300)
                : null;
        record(Severity.ERROR, component, operation, message, null, relatedEntityId, summary);
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "...";
    }
}
