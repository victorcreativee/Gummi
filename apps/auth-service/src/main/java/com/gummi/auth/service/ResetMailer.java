package com.gummi.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Delivers reset links in the background, so response times don't reveal who has an account. */
@Component
public class ResetMailer {

    private static final Logger log = LoggerFactory.getLogger(ResetMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;
    private final boolean logLinks;
    private final ExecutorService sender = Executors.newVirtualThreadPerTaskExecutor();

    public ResetMailer(
            ObjectProvider<JavaMailSender> mailSender,
            @Value("${gummi.mail.from}") String from,
            @Value("${gummi.mail.log-links}") boolean logLinks
    ) {
        this.mailSender = mailSender;
        this.from = from;
        this.logLinks = logLinks;
    }

    public void send(String email, String fullName, String link) {
        sender.execute(() -> deliver(email, fullName, link));
    }

    private void deliver(String email, String fullName, String link) {
        JavaMailSender mail = mailSender.getIfAvailable();
        if (mail == null) {
            if (logLinks) {
                log.info("Local password reset link for {}: {}", email, link);
            } else {
                log.warn("No email provider is set up, so a password reset could not be delivered.");
            }
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Reset your Gummi password");
        message.setText("""
                Hi %s,

                Someone asked to reset the password for your Gummi account. If it was you, open this link within 30 minutes:

                %s

                If it wasn't you, ignore this email and your password stays the same.

                Gummi
                """.formatted(fullName, link));
        try {
            mail.send(message);
        } catch (MailException e) {
            log.warn("Could not send a password reset email: {}", e.getMessage());
        }
    }
}
