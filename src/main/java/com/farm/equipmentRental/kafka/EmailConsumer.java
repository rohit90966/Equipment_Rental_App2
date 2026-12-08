
package com.farm.equipmentRental.kafka;

import com.farm.equipmentRental.entity.DltRecord;
import com.farm.equipmentRental.entity.OperationalEvent.Severity;
import com.farm.equipmentRental.kafka.events.EmailEvent;
import com.farm.equipmentRental.repository.DltRecordRepository;
import com.farm.equipmentRental.service.EmailService;
import com.farm.equipmentRental.service.OperationalEventService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

@Service
public class EmailConsumer {

    private static final Logger log = LoggerFactory.getLogger(EmailConsumer.class);

    private final EmailService emailService;
    private final DltRecordRepository dltRecordRepository;
    private final OperationalEventService operationalEventService;

    public EmailConsumer(
            EmailService emailService,
            DltRecordRepository dltRecordRepository,
            OperationalEventService operationalEventService) {
        this.emailService = emailService;
        this.dltRecordRepository = dltRecordRepository;
        this.operationalEventService = operationalEventService;
    }

    @RetryableTopic(
            attempts = "4",
            backoff = @Backoff(
                    delay = 1000,
                    multiplier = 2.0
            ),
            dltTopicSuffix = ".DLT"
    )
    @KafkaListener(topics = "Email-Event")
    public void consumeEmail(EmailEvent emailEvent) {

        log.info(
                "Received email event. Recipient={}, Subject={}",
                emailEvent.getTo(),
                emailEvent.getSubject()
        );

        try {
            emailService.sendMail(
                    emailEvent.getTo(),
                    emailEvent.getBody(),
                    emailEvent.getSubject()
            );

            log.info(
                    "Email sent successfully. Recipient={}, Subject={}",
                    emailEvent.getTo(),
                    emailEvent.getSubject()
            );

        } catch (Exception e) {
            log.error(
                    "Email processing failed. Recipient={}, Subject={}",
                    emailEvent.getTo(),
                    emailEvent.getSubject(),
                    e
            );

            // Rethrow so Spring Kafka can retry the message.
            throw e;
        }
    }

    /**
     * Handles messages that have exhausted all retries.
     * Persists a sanitized DLT record for admin inspection and controlled replay.
     * Does NOT store the full email body to avoid persisting PII.
     */
    @DltHandler
    public void handleDeadLetter(
            EmailEvent emailEvent,
            @Header(name = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String exceptionMessage,
            @Header(name = KafkaHeaders.ORIGINAL_TOPIC, required = false) String originalTopic) {

        log.error(
                "Email event moved to DLQ. Recipient={}, Subject={}. "
                        + "Manual investigation is required.",
                emailEvent.getTo(),
                emailEvent.getSubject()
        );

        try {
            // Sanitized summary: only the recipient email domain + subject (no body/PII)
            String recipientDomain = emailEvent.getTo() != null && emailEvent.getTo().contains("@")
                    ? "***@" + emailEvent.getTo().substring(emailEvent.getTo().indexOf('@') + 1)
                    : "unknown";
            String payloadSummary = "To=" + recipientDomain + ", Subject=" + emailEvent.getSubject();

            DltRecord record = new DltRecord();
            record.setTopic(originalTopic != null ? originalTopic : "Email-Event");
            record.setPayloadSummary(payloadSummary);
            record.setExceptionSummary(exceptionMessage != null
                    ? exceptionMessage.length() > 400 ? exceptionMessage.substring(0, 400) : exceptionMessage
                    : "Unknown");
            record.setStatus(DltRecord.DltStatus.PENDING);
            dltRecordRepository.save(record);

            operationalEventService.record(
                    Severity.ERROR,
                    "EmailConsumer",
                    "dltHandled",
                    "Email event moved to DLT. " + payloadSummary,
                    null, null,
                    exceptionMessage
            );

        } catch (Exception persistEx) {
            log.error("Failed to persist DLT record: {}", persistEx.getMessage());
        }
    }
}