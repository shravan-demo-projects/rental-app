package com.rental.service;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
 
@Service

public class EmailService {

  @Autowired
  private JavaMailSender mailSender;

  @Value("${frontend.url}")
  private String frontendUrl;
  
  @Value("${support.email}")
  private String supportEmail;


 
 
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
  
  public void sendContactFormSubmissionToSupport(String name, String email, String phone, String subject, String messageBody) {
      String fullMessage = "Hello Support Team,\n\n"
              + "You have received a new contact form submission from the WheelAssist Rental website.\n\n"
              + "Details are as follows:\n\n"
              + "Name: " + name + "\n"
              + "Email: " + email + "\n"
              + "Phone: " + phone + "\n"
              + "Subject: " + subject + "\n"
              + "Message:\n" + messageBody + "\n\n"
              + "Please address this issue promptly.\n\n"
              + "Best regards,\n"
              + "WheelAssist Rental Support Team";

      SimpleMailMessage message = new SimpleMailMessage();
      message.setTo(supportEmail);
      message.setSubject("New Contact Form Submission: " + subject);
      message.setText(fullMessage);

      mailSender.send(message);
  }

}

 