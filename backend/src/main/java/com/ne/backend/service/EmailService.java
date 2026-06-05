package com.ne.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
            log.info("Email sent to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    public void sendOtp(String to, String fullNames, String code) {
        String subject = "WASAC/REG – Your Login OTP Code";
        String body = String.format(
            "Dear %s,\n\nYour OTP login code is: %s\n\nThis code expires in 5 minutes.\n\nDo not share this code.\n\nWASAC/REG Utility Billing System",
            fullNames, code
        );
        sendEmail(to, subject, body);
    }

    public void sendBillNotification(String to, String customerName, String monthYear, double amount, String billRef) {
        String subject = "WASAC/REG – Utility Bill Generated: " + billRef;
        String body = String.format(
            "Dear %s,\n\nYour %s utility bill of %.2f FRW has been successfully processed.\n\nBill Reference: %s\n\nPlease ensure payment before the due date to avoid penalties.\n\nWASAC/REG Utility Billing System",
            customerName, monthYear, amount, billRef
        );
        sendEmail(to, subject, body);
    }

    public void sendPaymentConfirmation(String to, String customerName, String monthYear, double amount) {
        String subject = "WASAC/REG – Payment Received";
        String body = String.format(
            "Dear %s,\n\nYour payment of %.2f FRW for the %s utility bill has been received. Your bill is now fully paid.\n\nThank you.\n\nWASAC/REG Utility Billing System",
            customerName, monthYear, amount
        );
        sendEmail(to, subject, body);
    }

    public void sendCustomerWelcome(String to, String fullNames, String tempPassword) {
        String subject = "WASAC/REG – Your Customer Portal Account";
        String body = String.format(
            "Dear %s,\n\n"
          + "Your customer account has been created on the WASAC/REG Utility Billing System.\n\n"
          + "You can now log in to view your bills and payment history.\n\n"
          + "  Email:    %s\n"
          + "  Password: %s\n\n"
          + "Login steps:\n"
          + "  1. POST /api/auth/login  with your email and password\n"
          + "  2. Enter the OTP code sent to this email\n"
          + "  3. Use the returned token as Bearer auth on all requests\n\n"
          + "Please change your password after first login.\n\n"
          + "WASAC/REG Utility Billing System",
            fullNames, to, tempPassword
        );
        sendEmail(to, subject, body);
    }
}
