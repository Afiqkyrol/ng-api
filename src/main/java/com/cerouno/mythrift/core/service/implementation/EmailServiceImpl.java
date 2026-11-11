package com.cerouno.mythrift.core.service.implementation;

import com.cerouno.mythrift.core.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    public EmailServiceImpl(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    @Async
    @Override
    public void sendPasswordResetEmail(String toEmail, String newPassword) {
        if (toEmail == null || toEmail.isBlank()) {
            logger.warn("Password reset email skipped: Customer email is missing.");
            return;
        }

        try {
            logger.info("Sending password reset email to {}", toEmail);

            Context context = new Context();
            context.setVariable("newPassword", newPassword);

            String htmlContent = templateEngine.process("password-reset", context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("no-reply@crm.cerouno.dev", "CRM System");
            helper.setTo(toEmail);
            helper.setSubject("Password Reset");
            helper.setText(htmlContent, true);

            mailSender.send(message);
            logger.info("Password reset email sent successfully to {}", toEmail);

        } catch (MessagingException e) {
            logger.error("Failed to send password reset email to {}", toEmail, e);
        } catch (Exception e) {
            logger.error("Unexpected error while sending password reset email", e);
        }
    }
}
