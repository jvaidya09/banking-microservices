package com.banking.account.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Document(collection = "accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Account {

    @Id
    private String id;
    private String customerId;
    private String accountNumber;
    private String accountType; // SAVINGS, CHECKING, BUSINESS
    private BigDecimal balance;
    private String currency;
    private String status; // ACTIVE, INACTIVE, FROZEN
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}

