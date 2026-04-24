package com.banking.transaction.repository;

import com.banking.transaction.entity.Transaction;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends MongoRepository<Transaction, String> {
    List<Transaction> findByAccountNumber(String accountNumber);
    List<Transaction> findByAccountNumberAndStatus(String accountNumber, String status);
    Optional<Transaction> findByReferenceNumber(String referenceNumber);
}

