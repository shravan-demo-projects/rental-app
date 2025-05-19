// package com.rental.service;

// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.mail.SimpleMailMessage;
// import org.springframework.mail.javamail.JavaMailSender;
// import org.springframework.stereotype.Service;

// @Service
// public class EmailService {
//   @Autowired
//   private JavaMailSender mailSender;

//   public void sendVerificationEmail(String to, String token) {
//     SimpleMailMessage message = new SimpleMailMessage();
//     message.setTo(to);
//     message.setSubject("Email Verification");
//     message.setText("Click the link to verify your email: http://localhost:8080/auth/verify?token=" + token);
//     mailSender.send(message);
//   }
// }


package com.rental.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {
  @Autowired
  private JavaMailSender mailSender;

  public void sendVerificationEmail(String to, String token) {
    String verifyUrl = "http://localhost:8080/auth/verify?token=" + token;

    String htmlContent = "<html><body>" +
            "<p>Click the button below to verify your email:</p>" +
            "<a href=\"" + verifyUrl + "\" " +
            "style=\"display: inline-block; padding: 10px 20px; background-color: #4CAF50; " +
            "color: white; text-decoration: none; border-radius: 5px;\">Verify Email</a>" +
            "<p>If the button doesn't work, copy and paste this link into your browser:</p>" +
            "<p><a href=\"" + verifyUrl + "\">" + verifyUrl + "</a></p>" +
            "</body></html>";

    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

      helper.setTo(to);
      helper.setSubject("Email Verification");
      helper.setText(htmlContent, true); // 'true' = HTML

      mailSender.send(message);
    } catch (MessagingException e) {
      throw new RuntimeException("Failed to send verification email", e);
    }
  }
}
