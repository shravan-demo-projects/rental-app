package com.rental.service;
 
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import com.rental.entity.Role;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
 
@Service
public class EmailService {
 
    @Autowired
    private JavaMailSender mailSender;
 
    @Value("${support.email}")
    private String supportEmail;
    
    @Value("${frontend.url.user}")
    private String userFrontendUrl;

    @Value("${frontend.url.admin}")
    private String adminFrontendUrl;
    

    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify?token=" + token;
        String subject = "Email Verification";
        String htmlContent = "<p>Click the button below to verify your email:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify Email</a>";

        sendHtmlEmail(to, subject, htmlContent);
    }

    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
        String subject = "Password Reset Request";
        String htmlContent = "<p>Click the button below to reset your password:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#2196F3;color:white;text-decoration:none;border-radius:5px;\">Reset Password</a>";

        sendHtmlEmail(to, subject, htmlContent);
    }

    private String generateFrontendLink(Set<Role> roles) {
        return roles.contains(Role.ADMIN) ? adminFrontendUrl : userFrontendUrl;
    }

 
    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
        String fullMessage = "<p><strong>You have received a new contact form submission from the WheelAssist Rental website.</strong></p>" +
                "<p><strong>Name:</strong> " + name + "<br>" +
                "<strong>Email:</strong> " + email + "<br>" +
                "<strong>Subject:</strong> " + subject + "<br>" +
                "<strong>Message:</strong><br>" + messageBody + "</p>" +
                "<p>Please address this issue promptly.</p>";
 
        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + subject, fullMessage);
    }
 
    private void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
 
            helper.setFrom("shravan.akkenapelli@arnsofttech.com");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
 
            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
        }
    }
    
    
    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify-updated-email=" + token;
        String subject = "Verify your new email address";
        String htmlContent = "<p>You've recently updated your email address. Please verify it by clicking the button below:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify New Email</a>" +
                "<p>If you didn't request this change, please contact our support team immediately.</p>";

        sendHtmlEmail(to, subject, htmlContent);
    }

}
 
 