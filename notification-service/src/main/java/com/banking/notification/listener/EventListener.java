package com.banking.notification.listener;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class EventListener {

    @KafkaListener(topics = "banking-events", groupId = "notification-service-group")
    public void handleBankingEvent(String message) {
        System.out.println("Received Kafka event: " + message);
        // Process event and send notifications
    }

    @JmsListener(destination = "transaction.queue")
    public void handleTransactionMessage(String message) {
        System.out.println("Received JMS message: " + message);
        // Process JMS message and send notifications
    }

    @JmsListener(destination = "transaction.status.queue")
    public void handleTransactionStatusMessage(String message) {
        System.out.println("Received transaction status message: " + message);
        // Process status change and notify user
    }

}

