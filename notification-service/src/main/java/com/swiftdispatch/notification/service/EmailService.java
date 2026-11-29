package com.swiftdispatch.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Value("${notification.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${spring.mail.username:noreply@swiftdispatch.com}")
    private String fromEmail;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    public boolean sendEmail(String to, String subject, String body) {
        if (!emailEnabled || mailSender == null) {
            log.info("Email service disabled or not configured. Skipping email dispatch to: {}", to);
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);

            mailSender.send(message);
            log.info("Email successfully dispatched to {}", to);
            return true;
        } catch (Exception e) {
            log.warn("Failed to dispatch email to {}: {}", to, e.getMessage());
            return false;
        }
    }
}
