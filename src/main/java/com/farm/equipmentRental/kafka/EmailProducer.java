package com.farm.equipmentRental.kafka;

import com.farm.equipmentRental.kafka.events.EmailEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class EmailProducer {

    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;

    public EmailProducer(KafkaTemplate<String, EmailEvent> kafkaTemplate){
        this.kafkaTemplate=kafkaTemplate;
    }

    public void sendMail(EmailEvent emailEvent){
        Runnable send = () -> kafkaTemplate.send("Email-Event", emailEvent);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }
}
