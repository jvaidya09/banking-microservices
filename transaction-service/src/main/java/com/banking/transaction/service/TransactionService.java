package com.banking.transaction.service;

import com.banking.transaction.entity.Transaction;
import com.banking.transaction.repository.TransactionRepository;
import com.banking.transaction.dto.TransactionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final JmsTemplate jmsTemplate;

    @Transactional
    public Transaction createTransaction(TransactionRequest request) {
        Transaction transaction = new Transaction();
        transaction.setId(UUID.randomUUID().toString());
        transaction.setAccountNumber(request.getAccountNumber());
        transaction.setTransactionType(request.getTransactionType());
        transaction.setAmount(request.getAmount());
        transaction.setCurrency(request.getCurrency());
        transaction.setDescription(request.getDescription());
        transaction.setStatus("PENDING");
        transaction.setTransactionDate(LocalDateTime.now());
        transaction.setReferenceNumber(generateReferenceNumber());

        Transaction savedTransaction = transactionRepository.save(transaction);

        // Publish to Kafka
        kafkaTemplate.sendDefault("TransactionCreatedEvent", savedTransaction);

        // Send to JMS queue for further processing
        jmsTemplate.convertAndSend("transaction.queue", savedTransaction);

        return savedTransaction;
    }

    @Transactional
    public Transaction updateTransactionStatus(String transactionId, String status) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        transaction.setStatus(status);
        Transaction updatedTransaction = transactionRepository.save(transaction);

        // Publish status change event
        kafkaTemplate.sendDefault("TransactionStatusChangedEvent", updatedTransaction);

        // Send JMS message
        jmsTemplate.convertAndSend("transaction.status.queue", updatedTransaction);

        return updatedTransaction;
    }

    public List<Transaction> getTransactionsByAccount(String accountNumber) {
        return transactionRepository.findByAccountNumber(accountNumber);
    }

    public Transaction getTransactionByReference(String referenceNumber) {
        return transactionRepository.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
    }

    private String generateReferenceNumber() {
        return "TXN" + System.currentTimeMillis();
    }

}

