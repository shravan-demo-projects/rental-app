package com.rental.service;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
 
@Service

public class EmailService {

  @Autowired

  private JavaMailSender mailSender;

 
  private final String frontendUrl="http://localhost:8081/auth";
 
  public void sendVerificationEmail(String to, String token) {

	  String resetLink = frontendUrl + "/verify?token=" + token;

    SimpleMailMessage message = new SimpleMailMessage();

    message.setTo(to);

    message.setSubject("Email Verification");

    message.setText("Click the link to verify your email: " + resetLink);

    mailSender.send(message);

  }


  public void sendResetPasswordEmail(String to, String token) {

      String resetLink = frontendUrl + "/reset-password?token=" + token;

      SimpleMailMessage message = new SimpleMailMessage();

      message.setTo(to);

      message.setSubject("Password Reset Request");

      message.setText("Click the link to reset your password: " + resetLink);

      mailSender.send(message);

  }

}

 

//  package com.rental.service;

// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.mail.javamail.JavaMailSender;
// import org.springframework.mail.javamail.MimeMessageHelper;
// import org.springframework.stereotype.Service;

// import jakarta.mail.MessagingException;
// import jakarta.mail.internet.MimeMessage;

// @Service
// public class EmailService {

//     @Autowired
//     private JavaMailSender mailSender;

//     private final String frontendUrl = "http://localhost:8081/auth";

//     public void sendVerificationEmail(String to, String token) {
//         String link = frontendUrl + "/verify?token=" + token;
//         String subject = "Email Verification";
//         String body = "<p>Please verify your email by clicking the button below:</p>" +
//                       "<a href=\"" + link + "\" style=\"padding: 10px 20px; background-color: #28a745; color: white; text-decoration: none; border-radius: 5px;\">Verify Email</a>";

//         sendHtmlEmail(to, subject, body);
//     }

//     public void sendResetPasswordEmail(String to, String token) {
//         String link = frontendUrl + "/reset-password?token=" + token;
//         String subject = "Password Reset Request";
//         String body = "<p>Click the button below to reset your password:</p>" +
//                       "<a href=\"" + link + "\" style=\"padding: 10px 20px; background-color: #007bff; color: white; text-decoration: none; border-radius: 5px;\">Reset Password</a>";

//         sendHtmlEmail(to, subject, body);
//     }

//     private void sendHtmlEmail(String to, String subject, String htmlContent) {
//         try {
//             MimeMessage message = mailSender.createMimeMessage();
//             MimeMessageHelper helper = new MimeMessageHelper(message, true);

//             helper.setTo(to);
//             helper.setSubject(subject);
//             helper.setText(htmlContent, true); // true enables HTML

//             mailSender.send(message);
//         } catch (MessagingException e) {
//             // Log and handle error
//             e.printStackTrace();
//         }
//     }
// }
