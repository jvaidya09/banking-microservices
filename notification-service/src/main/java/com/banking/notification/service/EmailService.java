package com.banking.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Async
    public void sendTransactionNotification(String email, String accountNumber, String transactionType, String amount) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Banking Transaction Notification");
            message.setText("Dear Customer,\n\n" +
                    "A " + transactionType + " transaction of " + amount + " has been processed on your account " + accountNumber + ".\n\n" +
                    "Best regards,\nBanking System");
            message.setFrom("noreply@banking.com");

            mailSender.send(message);
            System.out.println("Email sent successfully to: " + email);
        } catch (Exception e) {
            System.err.println("Failed to send email: " + e.getMessage());
        }
    }

    @Async
    public void sendAccountNotification(String email, String message) {
        try {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setTo(email);
            mailMessage.setSubject("Account Notification");
            mailMessage.setText(message);
            mailMessage.setFrom("noreply@banking.com");

            mailSender.send(mailMessage);
            System.out.println("Account notification sent to: " + email);
        } catch (Exception e) {
            System.err.println("Failed to send notification: " + e.getMessage());
        }
    }

}

