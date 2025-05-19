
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


  private String frontendUrl="http://localhost:8081/auth";

  public void sendVerificationEmail(String to, String token) {
	  String resetLink = frontendUrl + "/verify?token=" + token;
    SimpleMailMessage message = new SimpleMailMessage();
    message.setTo(to);
    message.setSubject("Email Verification");
    message.setText("Click the link to verify your email: " + resetLink);
    mailSender.send(message);
  }
  
//  public void sendResetPasswordEmail(String to, String token) {
//	    SimpleMailMessage message = new SimpleMailMessage();
//	    message.setTo(to);
//	    message.setSubject("Password Reset Request");
//	    message.setText("Click the link to reset your password: http://localhost:8080/auth/reset-password?token=" + token);
//	    mailSender.send(message);
//	  }
  
  public void sendResetPasswordEmail(String to, String token) {
      String resetLink = frontendUrl + "/reset-password?token=" + token;
      SimpleMailMessage message = new SimpleMailMessage();
      message.setTo(to);
      message.setSubject("Password Reset Request");
      message.setText("Click the link to reset your password: " + resetLink);
      mailSender.send(message);

  }
}
