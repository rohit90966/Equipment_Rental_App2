
package com.farm.equipmentRental.kafka;

import com.farm.equipmentRental.kafka.events.EmailEvent;
import com.farm.equipmentRental.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

@Service
public class EmailConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(EmailConsumer.class);

    private final EmailService emailService;

    public EmailConsumer(EmailService emailService) {
        this.emailService = emailService;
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

    @DltHandler
    public void handleDeadLetter(EmailEvent emailEvent) {

        log.error(
                "Email event moved to DLQ. Recipient={}, Subject={}. "
                        + "Manual investigation is required.",
                emailEvent.getTo(),
                emailEvent.getSubject()
        );
    }
}