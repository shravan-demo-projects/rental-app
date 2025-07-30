//package com.rental.service;
// 
//import java.util.List;
//import java.util.Map;
//import java.util.Set;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.stereotype.Service;
//
//import com.rental.entity.RentalOrder;
//import com.rental.entity.Role;
//import jakarta.mail.MessagingException;
//import jakarta.mail.internet.MimeMessage;
// 
//@Service
//public class EmailService {
// 
//    @Autowired
//    private JavaMailSender mailSender;
// 
//    @Value("${support.email}")
//    private String supportEmail;
//    
//    @Value("${frontend.url.user}")
//    private String userFrontendUrl;
//
//    @Value("${frontend.url.admin}")
//    private String adminFrontendUrl;
//    
//
//    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify?token=" + token;
//        String subject = "Email Verification";
//        String htmlContent = "<p>Click the button below to verify your email:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify Email</a>";
//
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
//        String subject = "Password Reset Request";
//        String htmlContent = "<p>Click the button below to reset your password:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#2196F3;color:white;text-decoration:none;border-radius:5px;\">Reset Password</a>";
//
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    private String generateFrontendLink(Set<Role> roles) {
//        return roles.contains(Role.ADMIN) ? adminFrontendUrl : userFrontendUrl;
//    }
//
// 
//    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
//        String fullMessage = "<p><strong>You have received a new contact form submission from the WheelAssist Rental website.</strong></p>" +
//                "<p><strong>Name:</strong> " + name + "<br>" +
//                "<strong>Email:</strong> " + email + "<br>" +
//                "<strong>Subject:</strong> " + subject + "<br>" +
//                "<strong>Message:</strong><br>" + messageBody + "</p>" +
//                "<p>Please address this issue promptly.</p>";
// 
//        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + subject, fullMessage);
//    }
// 
//    private void sendHtmlEmail(String to, String subject, String htmlContent) {
//        try {
//            MimeMessage mimeMessage = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
// 
//            helper.setFrom("shravan.akkenapelli@arnsofttech.com");
//            helper.setTo(to);
//            helper.setSubject(subject);
//            helper.setText(htmlContent, true);
// 
//            mailSender.send(mimeMessage);
//        } catch (MessagingException e) {
//            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
//        }
//    }
//    
//    
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify-updated-email=" + token;
//        String subject = "Verify your new email address";
//        String htmlContent = "<p>You've recently updated your email address. Please verify it by clicking the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify New Email</a>" +
//                "<p>If you didn't request this change, please contact our support team immediately.</p>";
//
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//    
//    public void sendOrderConfirmationEmail(String to, RentalOrder order, List<Map<String, Object>> items) {
//        String subject = "Order Confirmation - Order #" + order.getId();
//
//        StringBuilder htmlContent = new StringBuilder();
//        htmlContent.append("<h2>Thank you for your rental!</h2>")
//                .append("<p><strong>Rental Period:</strong> ").append(order.getRentalDate())
//                .append(" to ").append(order.getReturnDate()).append("</p>")
//                .append("<p><strong>Order ID:</strong> ").append(order.getId()).append("</p>")
//                .append("<p><strong>Delivery Option:</strong> ").append(order.getDeliveryOption()).append("</p>")
//                .append("<table style='width:100%;border-collapse:collapse;margin-top:10px;'>")
//                .append("<tr style='background-color:#f2f2f2;'>")
//                .append("<th style='border:1px solid #ddd;padding:8px;'>Product</th>")
//                .append("<th style='border:1px solid #ddd;padding:8px;'>Quantity</th>")
//                .append("<th style='border:1px solid #ddd;padding:8px;'>Price</th>")
//                .append("</tr>");
//
//        for (Map<String, Object> item : items) {
//            htmlContent.append("<tr>")
//                    .append("<td style='border:1px solid #ddd;padding:8px;'>").append(item.get("productName")).append("</td>")
//                    .append("<td style='border:1px solid #ddd;padding:8px;'>").append(item.get("quantity")).append("</td>")
//                    .append("<td style='border:1px solid #ddd;padding:8px;'>$").append(item.get("price")).append("</td>")
//                    .append("</tr>");
//        }
//
//        htmlContent.append("</table>")
//                .append("<p style='margin-top:10px;'><strong>Total Paid:</strong> $").append(order.getTotalCost()).append("</p>")
//                .append("<p>We'll notify you about delivery updates shortly.<br>Thank you for choosing <strong>WheelAssist</strong>!</p>");
//
//        sendHtmlEmail(to, subject, htmlContent.toString());
//    }
//
//
//}
// 
// 

package com.rental.service;

import com.rental.entity.Driver;
import com.rental.entity.RentalOrder;
import com.rental.entity.Role;
import com.rental.entity.StoreLocation;
import com.rental.entity.User;
import com.rental.enums.DeliveryOption;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode; // Import RoundingMode
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMMM dd, yyyy");

    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify?token=" + token;
        String subject = "Email Verification - WheelAssist Rental";
        String htmlContent = "<p>Welcome to WheelAssist Rental!</p>" +
                "<p>To complete your registration, please verify your email address by clicking the button below:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify Email</a>" +
                "<p style=\"margin-top:15px;\">If you did not create an account with us, please ignore this email.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";

        sendHtmlEmail(to, subject, htmlContent);
    }

    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
        String subject = "Password Reset Request - WheelAssist Rental";
        String htmlContent = "<p>We received a request to reset your password for your WheelAssist Rental account.</p>" +
                "<p>To reset your password, please click the button below:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#2196F3;color:white;text-decoration:none;border-radius:5px;\">Reset Password</a>" +
                "<p style=\"margin-top:15px;\">This link is valid for a limited time. If you did not request a password reset, please ignore this email.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";

        sendHtmlEmail(to, subject, htmlContent);
    }

    private String generateFrontendLink(Set<Role> roles) {
        if (roles != null && roles.contains(Role.ADMIN)) {
            return adminFrontendUrl;
        }
        return userFrontendUrl;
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

    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
        String subject = "Verify your new email address - WheelAssist Rental";
        String htmlContent = "<p>You've recently updated your email address for your WheelAssist Rental account. Please verify it by clicking the button below:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify New Email</a>" +
                "<p style=\"margin-top:15px;\">If you didn't request this change, please contact our support team immediately.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";

        sendHtmlEmail(to, subject, htmlContent);
    }
//
//    public void sendOrderConfirmationEmail(String to,
//            RentalOrder order,
//            List<Map<String, Object>> items,
//            BigDecimal deliveryCharge,
//            BigDecimal securityDeposit,
//            DeliveryOption deliveryOption,
//            StoreLocation storeLocation,
//            Driver assignedDriver) {
//   String subject = "Your WheelAssist Rental Order #" + order.getId() + " - Confirmed!";
//
//   StringBuilder html = new StringBuilder();
//   html.append("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>")
//   .append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>")
//   .append("<title>Order Confirmation</title>")
//   .append("<style>")
//   .append("</style></head><body><div class='container'>")
//   .append("<div class='header'><h2>Thank You for Your Order!</h2></div>")
//   .append("<p>Hi ").append(order.getUser().getFirstName()).append(",</p>")
//   .append("<p>Your WheelAssist rental order <strong>#")
//   .append(order.getId()).append("</strong> has been confirmed.</p>")
//
//   .append("<div class='section'><h3>Order Details:</h3>")
//   .append("<p><strong>Order ID:</strong> ").append(order.getId()).append("</p>")
//   .append("<p><strong>Rental Period:</strong> ")
//   .append(order.getRentalDate().format(DATE_FORMATTER))
//   .append(" to ")
//   .append(order.getReturnDate().format(DATE_FORMATTER))
//   .append("</p>")
//   .append("<p><strong>Time Slot:</strong> ")
//   .append(order.getDeliveryTimeSlotLabel()).append("</p>")
//   .append("<p><strong>Delivery Option:</strong> ")
//   .append(deliveryOption == DeliveryOption.HOME_DELIVERY ? "Home Delivery" : "Store Pickup")
//   .append("</p>");
//
//   if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//   html.append("<p><strong>Delivery Address:</strong><br>")
//       .append(order.getDeliveryAddress().getStreet()).append(",<br>")
//       .append(order.getDeliveryAddress().getCity()).append(", ")
//       .append(order.getDeliveryAddress().getState()).append(" - ")
//       .append(order.getDeliveryAddress().getZipCode()).append("</p>");
//   if (assignedDriver != null) {
//   html.append("<p><strong>Your Driver:</strong> ")
//       .append(assignedDriver.getFirstName()).append(" ")
//       .append(assignedDriver.getLastName())
//       .append(" (Contact: ").append(assignedDriver.getPhoneNumber()).append(")</p>");
//        } else {
//       html.append("<p><strong>Driver Assignment:</strong> Pending — you’ll get another email once we assign someone.</p>");
//        }
//        } else {
//      html.append("<p><strong>Pickup Location:</strong><br>")
//          .append(storeLocation.getName()).append("<br>")
//          .append(storeLocation.getAddress())
//          .append("</p>");
//}
//
//     html.append("</div>"); 
//
//     html.append("<div class='section'><h3>Items Rented:</h3>")
//         .append("<table><thead><tr>")
//         .append("<th>Product</th><th>Quantity</th><th>Rental Cost/Item</th><th>Total</th>")
//         .append("</tr></thead><tbody>");
//
//    for (Map<String, Object> item : items) {
//        html.append("<tr>")
//            .append("<td>").append(item.get("ProductName")).append("</td>")
//            .append("<td>").append(item.get("Quantity")).append("</td>")
//            .append("<td>$").append(item.get("ProductTotalWeeklyCostPerItem")).append("</td>")
//            .append("<td>$").append(item.get("ProductTotalCost")).append("</td>")
//            .append("</tr>");
//          }
//
//            html.append("</tbody></table></div>");
//
//            html.append("<div class='section'><h3>Payment Summary:</h3>")
//
//                .append("<p><strong>Items Rental Cost:</strong> $")
//                .append(order.getTotalCost()
//                .subtract(deliveryCharge)
//                .subtract(securityDeposit)
//                .setScale(2, RoundingMode.HALF_UP))
//                .append("</p>")
//                .append("<p><strong>Security Deposit:</strong> $")
//                .append(securityDeposit.setScale(2, RoundingMode.HALF_UP))
//                .append("</p>");
//
//                if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//                   html.append("<p><strong>Delivery Charge:</strong> $")
//                       .append(deliveryCharge.setScale(2, RoundingMode.HALF_UP))
//                       .append("</p>");
//                                     }
//
//                       html.append("<p class='total'><strong>Total Paid:</strong> $")
//                           .append(order.getTotalCost().setScale(2, RoundingMode.HALF_UP))
//                           .append("</p></div>");
//
//                      html.append("<p>If you have any questions, reply to this email or visit your account:</p>")
//                          .append("<p><a href='").append(userFrontendUrl).append("/my-orders' class='button'>View My Orders</a></p>")
//                          .append("<div class='footer'>")
//                          .append("&copy; ").append(Year.now()).append(" WheelAssist Rental. All rights reserved.")
//                          .append("</div></div></body></html>");
//
//                          sendHtmlEmail(to, subject, html.toString());
//                 }
    
    public void sendOrderConfirmationEmail(String to,
            RentalOrder order,
            List<Map<String, Object>> items,
            BigDecimal deliveryCharge,
            BigDecimal securityDeposit,
            DeliveryOption deliveryOption,
            StoreLocation storeLocation,
            Driver assignedDriver) {

String subject = "Your WheelAssist Rental Order #" + order.getId() + " - Confirmed!";
StringBuilder html = new StringBuilder();

html.append("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>")
.append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>")
.append("<title>Order Confirmation</title>")
.append("<style>")
.append("body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }")
.append(".container { max-width: 600px; margin: 20px auto; padding: 20px; ")
.append("border: 1px solid #ddd; border-radius: 8px; }")
.append(".header { background-color: #f8f8f8; padding: 15px; ")
.append("text-align: center; border-bottom: 1px solid #eee; }")
.append(".header h2 { margin: 0; }")
.append(".section { margin-bottom: 20px; }")
.append("table { width: 100%; border-collapse: collapse; margin-top: 15px; }")
.append("th, td { border: 1px solid #eee; padding: 10px; text-align: left; }")
.append("th { background-color: #f2f2f2; }")
.append(".total { text-align: right; font-weight: bold; font-size: 1.1em; }")
.append(".button { display: inline-block; padding: 10px 20px; background-color: #007bff; ")
.append("color: #fff; text-decoration: none; border-radius: 5px; }")
.append(".footer { margin-top: 20px; text-align: center; font-size: 0.9em; ")
.append("color: #777; border-top: 1px solid #eee; padding-top: 15px; }")
.append("</style>")
.append("</head><body><div class='container'>")

.append("<div class='header'><h2>Thank You for Your Order!</h2></div>")
.append("<p>Hi ").append(order.getUser().getFirstName()).append(",</p>")
.append("<p>Your WheelAssist rental order <strong>#")
.append(order.getId()).append("</strong> has been confirmed.</p>")

.append("<div class='section'><h3>Order Details:</h3>")
.append("<p><strong>Order ID:</strong> ").append(order.getId()).append("</p>")
.append("<p><strong>Rental Period:</strong> ")
.append(order.getRentalDate().format(DATE_FORMATTER))
.append(" to ")
.append(order.getReturnDate().format(DATE_FORMATTER))
.append("</p>")
.append("<p><strong>Time Slot:</strong> ")
.append(order.getDeliveryTimeSlotLabel()).append("</p>")
.append("<p><strong>Delivery Option:</strong> ")
.append(deliveryOption == DeliveryOption.HOME_DELIVERY ? "Home Delivery" : "Store Pickup")
.append("</p>");

if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
html.append("<p><strong>Delivery Address:</strong><br>")
.append(order.getDeliveryAddress().getStreet()).append(",<br>")
.append(order.getDeliveryAddress().getCity()).append(", ")
.append(order.getDeliveryAddress().getState()).append(" - ")
.append(order.getDeliveryAddress().getZipCode()).append("</p>");
if (assignedDriver != null) {
html.append("<p><strong>Your Driver:</strong> ")
.append(assignedDriver.getFirstName()).append(" ")
.append(assignedDriver.getLastName())
.append(" (Contact: ").append(assignedDriver.getPhoneNumber()).append(")</p>");
} else {
html.append("<p><strong>Driver Assignment:</strong> Pending — you’ll get another email once we assign someone.</p>");
}
} else {
html.append("<p><strong>Pickup Location:</strong><br>")
.append(storeLocation.getName()).append("<br>")
.append(storeLocation.getAddress())
.append("</p>");
}

html.append("</div>");

html.append("<div class='section'><h3>Items Rented:</h3>")
.append("<table><thead><tr>")
.append("<th>Product</th><th>Quantity</th><th>Rental Cost/Item</th><th>Total</th>")
.append("</tr></thead><tbody>");

for (Map<String, Object> item : items) {
html.append("<tr>")
.append("<td>").append(item.get("ProductName")).append("</td>")
.append("<td>").append(item.get("Quantity")).append("</td>")
.append("<td>$").append(item.get("ProductTotalWeeklyCostPerItem")).append("</td>")
.append("<td>$").append(item.get("ProductTotalCost")).append("</td>")
.append("</tr>");
}

html.append("</tbody></table></div>"); 

html.append("<div class='section'><h3>Payment Summary:</h3>")
.append("<p><strong>Items Rental Cost:</strong> $")
.append(order.getTotalCost()
.subtract(deliveryCharge)
.subtract(securityDeposit)
.setScale(2, RoundingMode.HALF_UP))
.append("</p>")
.append("<p><strong>Security Deposit:</strong> $")
.append(securityDeposit.setScale(2, RoundingMode.HALF_UP))
.append("</p>");

if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
html.append("<p><strong>Delivery Charge:</strong> $")
.append(deliveryCharge.setScale(2, RoundingMode.HALF_UP))
.append("</p>");
}

html.append("<p class='total'><strong>Total Paid:</strong> $")
.append(order.getTotalCost().setScale(2, RoundingMode.HALF_UP))
.append("</p></div>");

html.append("<p>If you have any questions, reply to this email or visit your account:</p>")
.append("<p><a href='").append(userFrontendUrl).append("/my-orders' ")
.append("class='button'>View My Orders</a></p>")
.append("<div class='footer'>")
.append("&copy; ").append(Year.now()).append(" WheelAssist Rental. All rights reserved.")
.append("</div></div></body></html>");

sendHtmlEmail(to, subject, html.toString());
}


    public void sendDriverAssignmentEmail(String driverEmail, RentalOrder order, User customer) {
        String subject = "New Order Assignment - #" + order.getId() + " - WheelAssist Rental";

        StringBuilder htmlContent = new StringBuilder();
        htmlContent.append("<!DOCTYPE html>")
                .append("<html lang='en'>")
                .append("<head>")
                .append("<meta charset='UTF-8'>")
                .append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>")
                .append("<title>New Order Assignment</title>")
                .append("<style>")
                .append("body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }")
                .append(".container { max-width: 600px; margin: 20px auto; padding: 20px; border: 1px solid #ddd; border-radius: 8px; }")
                .append(".header { background-color: #f8f8f8; padding: 15px; text-align: center; border-bottom: 1px solid #eee; }")
                .append(".header h2 { margin: 0; color: #333; }")
                .append(".section { margin-bottom: 20px; }")
                .append("table { width: 100%; border-collapse: collapse; margin-top: 15px; }")
                .append("th, td { border: 1px solid #eee; padding: 10px; text-align: left; }")
                .append("th { background-color: #f2f2f2; }")
                .append(".footer { margin-top: 20px; text-align: center; font-size: 0.9em; color: #777; border-top: 1px solid #eee; padding-top: 15px; }")
                .append(".button { display: inline-block; padding: 10px 20px; background-color: #28a745; color: white; text-decoration: none; border-radius: 5px; }")
                .append("</style>")
                .append("</head>")
                .append("<body>")
                .append("<div class='container'>")
                .append("<div class='header'><h2>New Order Assigned to You!</h2></div>")
                .append("<p>Dear Driver,</p>")
                .append("<p>A new rental order has been assigned to you. Please review the details below:</p>")
                .append("<div class='section'>")
                .append("<h3>Order Details:</h3>")
                .append("<p><strong>Order ID:</strong> " + order.getId() + "</p>")
                .append("<p><strong>Delivery Type:</strong> Home Delivery</p>")
                .append("<p><strong>Scheduled Rental Date:</strong> " + order.getRentalDate().format(DATE_FORMATTER) + "</p>")
                .append("<p><strong>Scheduled Return Date:</strong> " + order.getReturnDate().format(DATE_FORMATTER) + "</p>")
                .append("<p><strong>Delivery Time Slot:</strong> " + order.getDeliveryTimeSlotLabel() + "</p>")
                .append("</div>")

                .append("<div class='section'>")
                .append("<h3>Customer Information:</h3>")
                .append("<p><strong>Name:</strong> " + customer.getFirstName() + " " + customer.getLastName() + "</p>")
                .append("<p><strong>Contact Email:</strong> " + customer.getEmail() + "</p>")
                .append("</div>")

                .append("<div class='section'>")
                .append("<h3>Delivery Address:</h3>")
                .append("<p>" + order.getDeliveryAddress().getStreet() + ",<br>")
                .append(order.getDeliveryAddress().getCity() + ", " + order.getDeliveryAddress().getState() + " - " + order.getDeliveryAddress().getZipCode() + "</p>")
                .append("</div>")

                .append("<div class='section'>")
                .append("<h3>Items to Deliver:</h3>")
                .append("<table>")
                .append("<thead>")
                .append("<tr>")
                .append("<th>Product</th>")
                .append("<th>Quantity</th>")
                .append("</tr>")
                .append("</thead>")
                .append("<tbody>");

        if (order.getRentalOrderItems() != null && !order.getRentalOrderItems().isEmpty()) {
            for (var orderItem : order.getRentalOrderItems()) {
                htmlContent.append("<tr>")
                        .append("<td>").append(orderItem.getProduct().getName()).append("</td>")
                        .append("<td>").append(orderItem.getQuantity()).append("</td>")
                        .append("</tr>");
            }
        } else {
            htmlContent.append("<tr><td colspan='2'><i>Item details will be available in your driver application.</i></td></tr>");
        }

        htmlContent.append("</tbody></table></div>")

                .append("<p>Please coordinate with the customer for a smooth delivery. You can access more details about this assignment in your driver portal:</p>")
                .append("<p><a href='" + adminFrontendUrl + "/driver/assignments' class='button'>View My Assignments</a></p>")
                .append("<div class='footer'>")
                .append("<p>&copy; ").append(java.time.Year.now()).append(" WheelAssist Rental. All rights reserved.</p>")
                .append("<p>This is an automated email, please do not reply.</p>")
                .append("</div>")
                .append("</div></body></html>");

        sendHtmlEmail(driverEmail, subject, htmlContent.toString());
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
            System.err.println("Failed to send email to " + to + " with subject '" + subject + "': " + e.getMessage());
            e.printStackTrace(); 
        }
    }
}