package com.rental.service;

import com.rental.entity.Driver;
import com.rental.entity.RentalOrder;
import com.rental.entity.RentalOrderItem;
import com.rental.entity.Role;
import com.rental.entity.StoreLocation;
import com.rental.entity.User;
import com.rental.enums.DeliveryOption;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;
    
    
    @Value("${admin.email.domain}")
    private String adminEmailCsv;


    @Value("${support.email}")
    private String supportEmail;

    @Value("${frontend.url.user}")
    private String userFrontendUrl;

    @Value("${frontend.url.admin}")
    private String adminFrontendUrl;

    @Value("${application.email}")
    private String applicationEmail;

    @Value("${customer.orders.email}")
    private String customerOrdersEmail;
    
    @Value("${app.public-base-url}")
    private String appBaseUrl;
    
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US);
    
//    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify?token=" + token;
//        String subject = "Email Verification - WheelAssist Rental";
//        String htmlContent =
//                "<p>Welcome to WheelAssist Rental!</p>" +
//                "<p>To complete your registration, please verify your email address by clicking the link below:</p>" +
//                "<p><a href=\"" + link + "\">" + link + "</a></p>" +
//                "<p>If you did not create an account with us, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }

    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify?token=" + token;
        String subject = "Email Verification - WheelAssist Rental";

        String htmlContent =
                "<p>Welcome to WheelAssist Rental!</p>" +
                "<p>To complete your registration, please verify your email address by clicking the button below:</p>" +
                "<p style=\"text-align:center;\">" +
                "  <a href=\"" + link + "\" " +
                "     style=\"display:inline-block; padding:10px 20px; font-size:16px; " +
                "            color:#ffffff; background-color:#28a745; text-decoration:none; " +
                "            border-radius:5px;\">" +
                "     Verify Email" +
                "  </a>" +
                "</p>" +
                "<p>If you did not create an account with us, please ignore this email.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";

        sendHtmlEmail(to, subject, htmlContent);
    }

    
    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
        String subject = "Password Reset Request - WheelAssist Rental";
        String htmlContent =
                "<p>We received a request to reset your password for your WheelAssist Rental account.</p>" +
                "<p>Reset your password using the link below:</p>" +
//                "<p><a href=\"" + link + "\">" + link + "</a></p>" +

"<p>" +
"<a href=\"" + link + "\" " +
"style=\"display: inline-block; padding: 10px 20px; font-size: 16px; " +
"color: #ffffff; background-color: #28a745; text-decoration: none; " +
"border-radius: 5px; font-weight: bold;\">" +
"Reset Password</a>" +
"</p>"+

                "<p>This link is valid for a limited time. If you did not request a password reset, please ignore this email.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
        sendHtmlEmail(to, subject, htmlContent);
    }
    
  


    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
        String fullMessage =
                "<p><strong>New contact form submission</strong></p>" +
                "<p><strong>Name:</strong> " + esc(name) + "<br>" +
                "<strong>Email:</strong> " + esc(email) + "<br>" +
                "<strong>Subject:</strong> " + esc(subject) + "<br>" +
                "<strong>Message:</strong><br>" + esc(messageBody) + "</p>";
        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + esc(subject), fullMessage);
    }

    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
        String subject = "Verify your new email address - WheelAssist Rental";

        String htmlContent =
                "<div style=\"font-family: Arial, sans-serif; color: #333; line-height: 1.6;\">" +
                "  <h2 style=\"color:#007bff; text-align:center;\">Confirm Your New Email</h2>" +
                "  <p style=\"text-align:center;\">You updated your email address for your WheelAssist Rental account. Please verify it using the button below:</p>" +
                "  <div style=\"text-align:center; margin: 30px 0;\">" +
                "    <a href=\"" + link + "\" " +
                "       style=\"display:inline-block; padding: 12px 25px; font-size:16px; " +
                "              color:#ffffff; background-color:#28a745; text-decoration:none; " +
                "              border-radius:8px; font-weight:bold;\">" +
                "       Verify New Email" +
                "    </a>" +
                "  </div>" +
                "  <p style=\"text-align:center; font-size:14px; color:#666;\">If you didn't request this change, contact our support team immediately.</p>" +
                "  <p style=\"text-align:center; margin-top:40px;\">Thank you,<br>The WheelAssist Rental Team</p>" +
                "</div>";

        sendHtmlEmail(to, subject, htmlContent);
    }

    
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
//        String subject = "Verify your new email address - WheelAssist Rental";
//        String htmlContent =
//                "<p>You updated your email address for your WheelAssist Rental account. Please verify it using the link below:</p>" +
//                "<p><a href=\"" + link + "\">" + link + "</a></p>" +
//                "<p>If you didn't request this change, contact our support team immediately.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
    
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
//        String subject = "Verify your new email address - WheelAssist Rental";
//
//        String htmlContent =
//                "<p>You updated your email address for your WheelAssist Rental account. Please verify it using the button below:</p>" +
//                "<p style=\"text-align:center;\">" +
//                "  <a href=\"" + link + "\" " +
//                "     style=\"display:inline-block; padding:10px 20px; font-size:16px; " +
//                "            color:#ffffff; background-color:#007bff; text-decoration:none; " +
//                "            border-radius:5px;\">" +
//                "     Verify Email" +
//                "  </a>" +
//                "</p>" +
//                "<p>If you didn't request this change, contact our support team immediately.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//
//        sendHtmlEmail(to, subject, htmlContent);
//    }
    
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        // Decide portal by target email first (admin list), ignore caller's roles
//        boolean isAdminEmail = false;
//        if (to != null && adminEmailCsv != null && !adminEmailCsv.isBlank()) {
//            String norm = to.trim().toLowerCase(Locale.ROOT);
//            for (String e : adminEmailCsv.split("\\s*,\\s*")) {
//                if (!e.isBlank() && norm.equals(e.trim().toLowerCase(Locale.ROOT))) {
//                    isAdminEmail = true;
//                    break;
//                }
//            }
//        }
//
//        // If target email is in admin list -> admin portal, else user portal
//        String base = isAdminEmail ? adminFrontendUrl : userFrontendUrl;
//        String link = base + "/verify-updated-email?token=" + token;
//        String subject = "Verify your new email address - WheelAssist Rental";
//
//        String htmlContent =
//                "<p>You updated your email address for your WheelAssist Rental account. Please verify it using the button below:</p>" +
//                "<p style=\"text-align:center;\">" +
//                "  <a href=\"" + link + "\" " +
//                "     style=\"display:inline-block; padding:10px 20px; font-size:16px; " +
//                "            color:#ffffff; background-color:#007bff; text-decoration:none; " +
//                "            border-radius:5px;\">" +
//                "     Verify Email" +
//                "  </a>" +
//                "</p>" +
//                "<p>If you didn't request this change, contact our support team immediately.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//
//        sendHtmlEmail(to, subject, htmlContent);
//    }


    
    public void sendOrderConfirmationEmail(
            String recipientEmail,
            RentalOrder order,
            List<Map<String, Object>> items,
            BigDecimal totalDeliveryCharge,
            BigDecimal totalSecurityDeposit,
            DeliveryOption deliveryOptionHint,
            StoreLocation storeLocationHint,
            Driver firstAssignedDriver) {

        String subject = "WheelAssist Rental – Order " + order.getId() + " confirmed";
        User u = order.getUser();
        String customerName = safe(u != null ? u.getFirstName() : null);

//        String customerOrdersEmail = System.getenv("CUSTOMER_ORDERS_URL");
        if (customerOrdersEmail == null || customerOrdersEmail.isBlank()) {
            customerOrdersEmail = "https://wheelassist.example.com";
        }
//        String supportEmail = System.getenv("SUPPORT_EMAIL");
        if (supportEmail == null || supportEmail.isBlank()) {
            supportEmail = "support@wheelassist.example.com";
        }

        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;max-width:1100px;margin:auto;\">");
        html.append("<h2 style=\"color:#2d3748;\">Order Confirmation</h2>");
        html.append("<p>Hello ").append(esc(customerName)).append(",</p>");
        html.append("<p>Thank you for your order. Your rental is confirmed.</p>");
        html.append("<p><strong>Order ID:</strong> ").append(order.getId()).append("<br>");
        html.append("<strong>Placed on:</strong> ").append(DATE_FMT.format(LocalDate.now())).append("</p>");

        html.append("<h3 style=\"color:#2d3748;margin-top:24px;\">Order Items</h3>");
        html.append("<div style=\"overflow:auto;\">");
        html.append("<table style=\"border-collapse:collapse;width:100%;min-width:1200px;font-size:14px;\">");
        html.append("<thead><tr style=\"background:#f7fafc;\">")
            .append(th("Product"))
            .append(th("Category"))
            .append(th("Qty"))
            .append(th("Rental Start"))
            .append(th("Rental End"))
            .append(th("Delivery Option"))
            .append(th("Store Name"))
            .append(th("Delivery Address / Store"))
            .append(th("Time Slot"))
            .append(th("Delivery Charge"))
            .append(th("Distance (mi)"))
            .append(th("Total Delivery Charge"))
            .append(th("Charge For Weeks"))
            .append(th("Weeks"))
            .append(th("Total Weekly Charge"))
            .append(th("Deposit"))
            .append(th("Total Deposit"))
            .append(th("Total"))
            .append("</tr></thead><tbody>");

        if (items != null && !items.isEmpty()) {
            for (Map<String, Object> it : items) {
                html.append("<tr>");

                String productName = esc(str(it, "productName", "name", "title"));
                String productImage = resolveFirstImage(it);
                if (!productImage.isEmpty()) {
                    html.append(tdProductWithImage(productImage, productName));
                } else {
                    html.append(td(productName, "min-width:180px;"));
                }

                String productCategory = esc(str(it, "productCategory", "category", "productCategoryName", "categoryName"));
                html.append(td(productCategory.isEmpty() ? "-" : productCategory));

                int qty = intVal(it, "productQuantity", "quantity", "Quantity", "qty");
                html.append(tdCenter(qty > 0 ? String.valueOf(qty) : "-"));

                html.append(td(fmtDate(val(it, "productRentalDate", "rentalDate", "startDate"))));
                html.append(td(fmtDate(val(it, "productReturnDate", "returnDate", "endDate"))));

                String delOptRaw = esc(str(it, "productDeliveryOption", "deliveryOption"));
                String delLabel = toDeliveryLabel(delOptRaw);
                html.append(td(delLabel));

                String storeName = resolveStoreName(it);
                html.append(td(storeName));

                String addrLine = resolveAddressOrStoreLine(it, delOptRaw);
                html.append(td(addrLine, "min-width:200px;"));

                String slot = esc(str(it,
                        "productDeliveryTimeSlotLabel",
                        "deliveryTimeSlotLabel",
                        "timeSlotLabel",
                        "slot",
                        "productPickupTimeSlotLabel",
                        "pickupTimeSlotLabel"));
                html.append(td(slot.isEmpty() ? "-" : slot));

                BigDecimal perDelivery = money(it, "productDeliveryCharge", "deliveryPerUnit");
                html.append(tdRight(perDelivery == null ? "-" : currency(perDelivery)));

                String miles = esc(str(it, "productDistanceMiles", "distanceMiles"));
                html.append(tdRight(miles.isEmpty() ? "-" : miles));

                BigDecimal totalDelivery = money(it, "productTotalDeliveryCharge");
                if (totalDelivery == null && perDelivery != null && qty > 0) {
                    totalDelivery = perDelivery.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                }
                html.append(tdRight(totalDelivery == null ? "-" : currency(totalDelivery)));

                BigDecimal weeklyPer = money(it, "productWeeklyCharge", "weeklyPerUnit");
                html.append(tdRight(weeklyPer == null ? "-" : currency(weeklyPer)));

                int weeks = intVal(it, "productRentalWeeks", "rentalWeeks", "weeks");
                if (weeks <= 0) {
                    weeks = deriveWeeks(
                            parseLocalDate(val(it, "productRentalDate", "rentalDate", "startDate")),
                            parseLocalDate(val(it, "productReturnDate", "returnDate", "endDate")));
                }
                html.append(tdCenter(weeks > 0 ? String.valueOf(weeks) : "-"));

                BigDecimal totalWeekly = money(it, "productTotalWeeklyCharge");
                if (totalWeekly == null && weeklyPer != null && qty > 0) {
                    totalWeekly = weeklyPer.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                }
                html.append(tdRight(totalWeekly == null ? "-" : currency(totalWeekly)));

                BigDecimal depositPer = money(it, "productSecurityDeposit", "depositPerUnit");
                html.append(tdRight(depositPer == null ? "-" : currency(depositPer)));

                BigDecimal totalDepositLine = money(it, "productTotalSecurityDeposit");
                if (totalDepositLine == null && depositPer != null && qty > 0) {
                    totalDepositLine = depositPer.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                }
                html.append(tdRight(totalDepositLine == null ? "-" : currency(totalDepositLine)));

                BigDecimal lineTotal = money(it, "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
                html.append("<td style=\"border:1px solid #e2e8f0;padding:8px;font-weight:600;text-align:right;\">")
                    .append(lineTotal == null ? "-" : currency(lineTotal)).append("</td>");

                html.append("</tr>");
            }
        }
        html.append("</tbody></table>");
        html.append("</div>");

        html.append("<h4 style=\"color:#2d3748;margin-top:16px;\">Calculation Details</h4>");
        html.append("<div style=\"overflow:auto;\">");
        html.append("<table style=\"border-collapse:collapse;width:100%;min-width:900px;font-size:13px;\">");
        html.append("<thead><tr style=\"background:#edf2f7;\">")
            .append(th("Product"))
            .append(th("Product Price"))
            .append(th("Product Total Price"))
            .append(th("Product Total Rental Amount"))
            .append(th("Product Final Rental Amount"))
            .append("</tr></thead><tbody>");
        if (items != null && !items.isEmpty()) {
            for (Map<String, Object> it : items) {
                String name = esc(str(it, "productName", "name"));
                int qty = intVal(it, "productQuantity", "quantity", "Quantity", "qty");

                BigDecimal price = money(it, "productPrice", "price");
                BigDecimal totalAmount = money(it, "productTotalAmount", "totalAmount");
                if (price == null) {
                    if (totalAmount != null && qty > 0) {
                        price = totalAmount.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);
                    } else {
                        BigDecimal finalLine = money(it, "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
                        if (finalLine != null && qty > 0) {
                            price = finalLine.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);
                        }
                    }
                }
                if (totalAmount == null && price != null && qty > 0) {
                    totalAmount = price.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                }

                BigDecimal weeklyPer = money(it, "productWeeklyCharge", "weeklyPerUnit");
                BigDecimal depositPer = money(it, "productSecurityDeposit", "depositPerUnit");
                BigDecimal deliveryPer = money(it, "productDeliveryCharge", "deliveryPerUnit");
                BigDecimal totalRentalAmount = money(it, "productTotalRentalAmount");
                if (totalRentalAmount == null && qty > 0) {
                    BigDecimal per = nz(weeklyPer).add(nz(depositPer)).add(nz(deliveryPer));
                    if (per.signum() != 0) {
                        totalRentalAmount = per.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                    }
                }

                BigDecimal finalLine = money(it, "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");

                html.append("<tr>");
                html.append(td(name));
                html.append(tdRight(price == null ? "-" : currency(price)));
                html.append(tdRight(totalAmount == null ? "-" : currency(totalAmount)));
                html.append(tdRight(totalRentalAmount == null ? "-" : currency(totalRentalAmount)));
                html.append(tdRight(finalLine == null ? "-" : currency(finalLine)));
                html.append("</tr>");
            }
        }
        html.append("</tbody></table>");
        html.append("</div>");

        // Totals and pay-now
        BigDecimal totalWeeklyChargeBD = sumOrCompute(items, "productTotalWeeklyCharge", "productWeeklyCharge", "weeklyPerUnit");
        BigDecimal totalSecurityDepositBD = totalSecurityDeposit != null
                ? totalSecurityDeposit
                : sumOrCompute(items, "productTotalSecurityDeposit", "productSecurityDeposit", "depositPerUnit");
        BigDecimal totalDeliveryChargeBD = totalDeliveryCharge != null
                ? totalDeliveryCharge
                : sumOrCompute(items, "productTotalDeliveryCharge", "productDeliveryCharge", "deliveryPerUnit");

        BigDecimal homeDeliveryAmount = sumByDeliveryOption(items, "HOME_DELIVERY", "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
        BigDecimal storePickupAmount = sumByDeliveryOption(items, "STORE_PICKUP", "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");

        boolean consent = Boolean.TRUE.equals(order.getCardOnFileConsent());
        BigDecimal storePickupDepositNow = sumByDeliveryOption(items, "STORE_PICKUP", "productTotalSecurityDeposit");
        if (storePickupDepositNow == null || storePickupDepositNow.signum() == 0) {
            storePickupDepositNow = sumByDeliveryOption(items, "STORE_PICKUP", "productSecurityDeposit", "depositPerUnit");
        }
        storePickupDepositNow = nz(storePickupDepositNow);

        BigDecimal totalPayNowForStorePickup = consent ? storePickupDepositNow : nz(storePickupAmount);
        BigDecimal totalDueAtPickupForStorePickup = nz(storePickupAmount)
                .subtract(totalPayNowForStorePickup)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal fullTotal = nz(homeDeliveryAmount).add(nz(storePickupAmount)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal payNow = nz(homeDeliveryAmount).add(nz(totalPayNowForStorePickup)).setScale(2, RoundingMode.HALF_UP);

        boolean hasStorePickup = storePickupAmount != null && storePickupAmount.signum() != 0;
        boolean fullyPaidForStorePickup = hasStorePickup && totalDueAtPickupForStorePickup.signum() == 0;

        html.append("<div style=\"margin-top:16px;padding-top:12px;border-top:1px solid #e2e8f0;font-size:14px;\">");
        html.append("<div><strong>Total Weekly Charge:</strong> ").append(currency(totalWeeklyChargeBD)).append("</div>");
        html.append("<div><strong>Total Security Deposit:</strong> ").append(currency(totalSecurityDepositBD)).append("</div>");
        if (totalDeliveryChargeBD.signum() != 0) {
            html.append("<div><strong>Total Delivery Charge:</strong> ").append(currency(totalDeliveryChargeBD)).append("</div>");
        }
        if (homeDeliveryAmount != null && homeDeliveryAmount.signum() != 0) {
            html.append("<div><strong>Home Delivery Amount:</strong> ").append(currency(homeDeliveryAmount)).append("</div>");
        }
        if (storePickupAmount != null && storePickupAmount.signum() != 0) {
            html.append("<div><strong>Store Pickup Amount:</strong> ").append(currency(storePickupAmount)).append("</div>");
            html.append("<div><strong>Pay Now for Store Pickup:</strong> ").append(currency(totalPayNowForStorePickup)).append("</div>");
            html.append("<div><strong>Due at Pickup:</strong> ").append(currency(totalDueAtPickupForStorePickup)).append("</div>");
        }
        html.append("<div><strong>Total Amount:</strong> ").append(currency(fullTotal)).append("</div>");
        html.append("<div style=\"font-size:16px;font-weight:700;color:#22543d;\">Paid: ").append(currency(payNow)).append("</div>");

        // Store pickup note (only when applicable)
        if (hasStorePickup) {
            html.append("<div style=\"font-size:12px;color:#718096;margin-top:8px;\">");
            if (fullyPaidForStorePickup) {
                html.append("Store pickup selected. Paid in full for store pickup items. Nothing is due at pickup.");
            } else {
                html.append("Store pickup selected. You paid the deposit now. Please pay the remaining at pickup: ")
                    .append(currency(totalDueAtPickupForStorePickup))
                    .append(".");
            }
            html.append("</div>");
        }
        html.append("</div>");

        html.append("<div style=\"margin-top:24px;font-size:13px;color:#4a5568;\">")
            .append("Manage your order: <a href=\"").append(customerOrdersEmail).append("/my-orders\">My Orders</a><br>")
            .append("For help, reply to this email or contact <a href=\"mailto:")
            .append(supportEmail).append("\">").append(supportEmail).append("</a><br>")
            .append("&copy; ").append(Year.now()).append(" WheelAssist Rental")
            .append("</div>");
        html.append("</div>");

        sendHtmlEmail(recipientEmail, subject, html.toString());
    }

    public void sendDriverAssignmentEmail(String driverEmail, RentalOrder order, User customer) {
        String subject = "New Delivery Assignment – Order #" + order.getId();

        StringBuilder sb = new StringBuilder();
        sb.append("WheelAssist Rental\n")
          .append("New Delivery Assignment\n\n")
          .append("Order ID: ").append(order.getId()).append("\n")
          .append("Customer: ").append(safe(customer != null ? customer.getFirstName() : null))
          .append(" ").append(safe(customer != null ? customer.getLastName() : null)).append("\n")
          .append("Contact:  ").append(safe(customer != null ? customer.getEmail() : null)).append("\n\n")
          .append("This is an automated message.\n");
        sendPlainEmail(driverEmail, subject, sb.toString());
    }
    public void sendDriverAssignmentEmail(Driver driver,
                                         RentalOrder order,
                                         List<RentalOrderItem> items) {
        if (driver == null || driver.getEmail() == null || order == null) return;

        User customer = order.getUser();
        String customerName  = (customer != null)
                ? (safe(customer.getFirstName()) + " " + safe(customer.getLastName())).trim()
                : "";
        String customerEmail = customer != null ? safe(customer.getEmail()) : "";

        String subject = "Delivery Assignment – Order " + order.getId();

        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;max-width:900px;margin:auto;\">");
        html.append("<h2 style=\"color:#2d3748;margin-bottom:6px;\">New Delivery Assignment</h2>");
        html.append("<div style=\"color:#4a5568;margin-bottom:16px;\">")
            .append("<div><b>Order ID:</b> ").append(order.getId()).append("</div>")
            .append("<div><b>Driver:</b> ").append(esc(safe(driver.getFirstName())))
            .append(" ").append(esc(safe(driver.getLastName()))).append("</div>")
            .append("<div><b>Customer:</b> ").append(esc(customerName)).append("</div>")
            .append("<div><b>Customer Email:</b> ").append(esc(customerEmail)).append("</div>")
            .append("</div>");

        html.append("<h3 style=\"color:#2d3748;margin:12px 0 8px;\">Stops & Items</h3>");
        html.append("<div style=\"overflow:auto;\">");
        html.append("<table style=\"border-collapse:collapse;width:100%;min-width:820px;font-size:14px;\">")
            .append("<thead><tr style=\"background:#edf2f7;\">")
            .append(th("Pickup From"))
            .append(th("Deliver To"))
            .append(th("Window / Date"))
            .append(th("Item"))
            .append(th("Qty"))
            .append("</tr></thead><tbody>");

        if (items != null && !items.isEmpty()) {
            for (RentalOrderItem it : items) {
                String pickupFrom;
                StoreLocation origin = it.getStoreLocation();
                if (origin != null) {
                    pickupFrom = esc(joinStore(origin));
                } else {
                    pickupFrom = "Warehouse / TBD (see dispatcher)";
                }

                String deliverTo;
                if (it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY && it.getDeliveryAddress() != null) {
                    deliverTo = esc(joinDeliveryAddress(it));
                } else if (it.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
                    deliverTo = "Customer pickup at store";
                } else {
                    deliverTo = "-";
                }

                String slot = safe(it.getDeliveryTimeSlotLabel());
                String when = (it.getRentalDate() != null ? DATE_FMT.format(it.getRentalDate()) : "-");
                String window = (slot.isBlank() ? when : (when + " · " + slot));

                String itemName = it.getProduct() != null ? safe(it.getProduct().getName()) : "Item";
                String qty = String.valueOf(it.getQuantity());


                html.append("<tr>")
                    .append(td(pickupFrom))
                    .append(td(deliverTo))
                    .append(td(window))
                    .append(td(esc(itemName)))
                    .append(tdCenter(qty))
                    .append("</tr>");
            }
        } else {
            html.append("<tr><td colspan=\"6\" style=\"border:1px solid #e2e8f0;padding:10px;\">No items found on this assignment.</td></tr>");
        }

        html.append("</tbody></table></div>");

        sendHtmlEmail(driver.getEmail(), subject, html.toString());
    }
    public void sendStorePickupBarcodeEmailToCustomer(User customer, RentalOrderItem item, String barcodeImageUrl) {
        sendStorePickupBarcodeEmailToCustomer(customer, item, barcodeImageUrl, null);
    }

    public void sendStorePickupBarcodeEmailToCustomer(User customer, RentalOrderItem item, String barcodeImageUrl, byte[] inlinePng) {
        String subject = "Your pickup barcode – Order " + item.getRentalOrder().getId();
        String cid = "pickup_" + item.getId();
        StringBuilder html = new StringBuilder();
        html.append("<p>Hello ").append(esc(customer != null ? customer.getFirstName() : "")).append(",</p>")
            .append("<p>Your item is ready for pickup. Show this barcode at the store.</p>")
            .append("<p><strong>Order:</strong> ").append(item.getRentalOrder().getId()).append("<br/>")
            .append("<strong>Item:</strong> ").append(esc(item.getProduct() != null ? item.getProduct().getName() : "Item")).append("</p>");

        if (inlinePng != null && inlinePng.length > 0) {
            html.append("<p><img src=\"cid:").append(cid).append("\" alt=\"Pickup Barcode\"/></p>");
        } else if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
            html.append("<p><img src=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\" alt=\"Pickup Barcode\"/></p>");
        } else {
            html.append("<p><i>No barcode image available</i></p>");
        }
        if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
            html.append("<p>If you can't see the image, open this link: ")
                .append("<a href=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\">barcode</a></p>");
        }

        html.append("<p>Thanks,<br/>WheelAssist Rental</p>");

        if (inlinePng != null && inlinePng.length > 0) {
            sendHtmlEmailWithInline(customer.getEmail(), subject, html.toString(), cid, inlinePng, "image/png");
        } else {
            sendHtmlEmail(customer.getEmail(), subject, html.toString());
        }
    }

    public void sendOutForDeliveryEmailWithReturnBarcode(User customer, RentalOrderItem item, String barcodeImageUrl) {
        sendOutForDeliveryEmailWithReturnBarcode(customer, item, barcodeImageUrl, null);
    }

    public void sendOutForDeliveryEmailWithReturnBarcode(User customer, RentalOrderItem item, String barcodeImageUrl, byte[] inlinePng) {
        String subject = "Your item is pickedup – Return barcode inside (Order " + item.getRentalOrder().getId() + ")";
        String cid = "return_" + item.getId();
        StringBuilder html = new StringBuilder();
        html.append("<p>Hello ").append(esc(customer != null ? customer.getFirstName() : "")).append(",</p>")
            .append("<p>Your item is pickedup. Keep this barcode safe for returning the item.</p>")
            .append("<p><strong>Order:</strong> ").append(item.getRentalOrder().getId()).append("<br/>")
            .append("<strong>Item:</strong> ").append(esc(item.getProduct() != null ? item.getProduct().getName() : "Item")).append("</p>");

        if (inlinePng != null && inlinePng.length > 0) {
            html.append("<p><img src=\"cid:").append(cid).append("\" alt=\"Return Barcode\"/></p>");
        } else if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
            html.append("<p><img src=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\" alt=\"Return Barcode\"/></p>");
        }
        if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
            html.append("<p>If you can't see the image, open this link: ")
                .append("<a href=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\">barcode</a></p>");
        }

        html.append("<p>Thanks,<br/>WheelAssist Rental</p>");

        if (inlinePng != null && inlinePng.length > 0) {
            sendHtmlEmailWithInline(customer.getEmail(), subject, html.toString(), cid, inlinePng, "image/png");
        } else {
            sendHtmlEmail(customer.getEmail(), subject, html.toString());
        }
    }

    public void sendPickupProofEmail(User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
        sendProofEmail("Pickup Proof Photos", "pickup", customer, item, imageUrls, inlineImages);
    }

    public void sendDeliveryProofEmail(User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
        sendProofEmail("Delivery Proof Photos", "delivery", customer, item, imageUrls, inlineImages);
    }

    public void sendReturnProofEmail(User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
        sendProofEmail("Return Proof Photos", "return", customer, item, imageUrls, inlineImages);
    }

    private void sendProofEmail(String title, String cidPrefix, User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
        String subject = title + " – Order #" + item.getRentalOrder().getId();

        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;max-width:900px;margin:auto;\">");
        html.append("<h3 style=\"color:#2d3748;\">").append(esc(title)).append("</h3>");
        html.append("<p>Hello ").append(esc(customer != null ? customer.getFirstName() : "")).append(",</p>");
        html.append("<p>Below are the proof photos for your rental item.</p>");
        html.append("<p><strong>Order:</strong> #").append(item.getRentalOrder().getId())
            .append("<br/><strong>Item:</strong> ").append(esc(item.getProduct() != null ? item.getProduct().getName() : "Item"))
            .append("</p>");

        Map<String, byte[]> cidMap = new LinkedHashMap<>();
        List<String> links = imageUrls != null ? imageUrls : Collections.emptyList();
        int count = Math.max(links.size(), inlineImages != null ? inlineImages.size() : 0);

        if (count == 0) {
            html.append("<p><i>No images available.</i></p>");
        } else {
            html.append("<div style=\"display:flex;flex-wrap:wrap;gap:8px;\">");
            for (int i = 0; i < count; i++) {
                String cid = cidPrefix + "_" + item.getId() + "_" + i;
                byte[] data = (inlineImages != null && i < inlineImages.size()) ? inlineImages.get(i) : null;
                String url = (links != null && i < links.size()) ? links.get(i) : null;

                if (data != null && data.length > 0) {
                    cidMap.put(cid, data);
                    html.append("<div style=\"width:180px;height:180px;border:1px solid #e2e8f0;border-radius:6px;display:flex;align-items:center;justify-content:center;overflow:hidden;\">")
                        .append("<img src=\"cid:").append(cid).append("\" alt=\"").append(esc(title)).append("\" style=\"max-width:100%;max-height:100%;\"/>")
                        .append("</div>");
                } else if (url != null && !url.isBlank()) {
                    html.append("<div style=\"width:180px;height:180px;border:1px solid #e2e8f0;border-radius:6px;display:flex;align-items:center;justify-content:center;overflow:hidden;\">")
                        .append("<img src=\"").append(ensureAbsoluteUrl(url)).append("\" alt=\"").append(esc(title)).append("\" style=\"max-width:100%;max-height:100%;\"/>")
                        .append("</div>");
                }
            }
            html.append("</div>");

            if (!links.isEmpty()) {
                html.append("<div style=\"margin-top:10px;font-size:13px;color:#4a5568;\">")
                    .append("<div>If images are blocked, use these links:</div><ul>");
                for (String u : links) {
                    if (u != null && !u.isBlank()) {
                        String abs = ensureAbsoluteUrl(u);
                        html.append("<li><a href=\"").append(abs).append("\">").append(abs).append("</a></li>");
                    }
                }
                html.append("</ul></div>");
            }
        }

        html.append("<p>Thanks,<br/>WheelAssist Rental</p>");
        html.append("</div>");

        if (!cidMap.isEmpty()) {
            sendHtmlEmailWithMultipleInlines(customer.getEmail(), subject, html.toString(), cidMap, "image/jpeg");
        } else {
            sendHtmlEmail(customer.getEmail(), subject, html.toString());
        }
    }

    public void sendDueDateReminderEmail(String toEmail, RentalOrderItem item) {
        if (toEmail == null || item == null) return;

        String productName = (item.getProduct() != null && item.getProduct().getName() != null)
                ? item.getProduct().getName()
                : "your rental item";
        LocalDate due = item.getReturnDate();

        String subject = "Reminder: Rental due on " + (due != null ? due : "upcoming date");
        String html = """
                <div style="font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:1.5">
                  <p>Hi,</p>
                  <p>This is a friendly reminder that your rental will be due soon.</p>
                  <ul>
                    <li><b>Item:</b> %s</li>
                    <li><b>Due date:</b> %s</li>
                    <li><b>Quantity:</b> %d</li>
                  </ul>
                  <p>Please ensure it’s ready for return or extension before the due date.</p>
                  <p>Thank you,<br/>Rental Support</p>
                </div>
                """.formatted(productName, due != null ? due.toString() : "-", item.getQuantity());

        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, StandardCharsets.UTF_8.name());
            helper.setTo(toEmail);
            helper.setFrom(applicationEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(msg);
        } catch (Exception ex) {
            System.err.println("Failed to send due date reminder: " + ex.getMessage());
        }
    }

    private void sendPlainEmail(String toAddress, String subject, String textBody) {
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
            helper.setFrom(applicationEmail);
            helper.setTo(toAddress);
            helper.setSubject(subject);
            helper.setText(textBody, false);
            mailSender.send(msg);
        } catch (MessagingException e) {
            System.err.println("Failed to send email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void sendHtmlEmail(String toAddress, String subject, String html) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(applicationEmail);
            helper.setTo(toAddress);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            System.err.println("Failed to send email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void sendHtmlEmailWithInline(String toAddress, String subject, String html, String cid, byte[] data, String contentType) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(applicationEmail);
            helper.setTo(toAddress);
            helper.setSubject(subject);
            helper.setText(html, true);
            helper.addInline(cid, new ByteArrayResource(data), contentType != null ? contentType : "application/octet-stream");
            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            System.err.println("Failed to send inline email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void sendHtmlEmailWithMultipleInlines(String toAddress, String subject, String html, Map<String, byte[]> cidToBytes, String contentTypeHint) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(applicationEmail);
            helper.setTo(toAddress);
            helper.setSubject(subject);
            helper.setText(html, true);

            String contentType = (contentTypeHint == null || contentTypeHint.isBlank()) ? "image/jpeg" : contentTypeHint;
            for (Map.Entry<String, byte[]> e : cidToBytes.entrySet()) {
                if (e.getValue() != null && e.getValue().length > 0) {
                    helper.addInline(e.getKey(), new ByteArrayResource(e.getValue()), contentType);
                }
            }
            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            System.err.println("Failed to send multi-inline email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
            e.printStackTrace();
        }
    }
//    private String generateFrontendLink(Set<Role> roles) {
//        if (roles != null && roles.contains(Role.ADMIN)) {
//            return adminFrontendUrl;
//        }
//        return userFrontendUrl;
//    }
    
    private String generateFrontendLink(Set<Role> roles) {
        try {
            boolean isAdmin = roles != null && roles.stream()
                .anyMatch(r -> r != null && "ADMIN".equalsIgnoreCase(
                    r.getName() != null ? r.getName().trim() : null));
            return isAdmin ? adminFrontendUrl : userFrontendUrl;
        } catch (Exception e) {
            return userFrontendUrl; // safe fallback
        }
    }


    private static String th(String text) {
        return "<th style=\"border:1px solid #e2e8f0;padding:8px;text-align:left;\">" + esc(text) + "</th>";
    }

    private static String td(String text) { return td(text, null); }

    private static String td(String text, String extraStyle) {
        String style = "border:1px solid #e2e8f0;padding:8px;" + (extraStyle != null ? extraStyle : "");
        return "<td style=\"" + style + "\">" + (text == null || text.isEmpty() ? "-" : text) + "</td>";
    }

    private static String tdCenter(String text) {
        return "<td style=\"border:1px solid #e2e8f0;padding:8px;text-align:center;\">" +
                (text == null || text.isEmpty() ? "-" : text) + "</td>";
    }

    private static String tdRight(String text) {
        return "<td style=\"border:1px solid #e2e8f0;padding:8px;text-align:right;\">" +
                (text == null || text.isEmpty() ? "-" : text) + "</td>";
    }

    private static String tdProductWithImage(String imageUrl, String name) {
        return "<td style=\"border:1px solid #e2e8f0;padding:8px;min-width:180px;\">" +
                "<div style=\"display:flex;align-items:center;gap:8px;\">" +
                "<img src=\"" + esc(imageUrl) + "\" alt=\"" + esc(name) + "\" style=\"width:40px;height:40px;object-fit:cover;border-radius:4px;\"/>" +
                "<span>" + esc(name) + "</span>" +
                "</div></td>";
    }

    private static String resolveFirstImage(Map<String, Object> it) {
        Object imgs = it.get("productImages");
        if (imgs instanceof List<?> list && !list.isEmpty()) {
            Object first = list.get(0);
            return first == null ? "" : String.valueOf(first);
        }
        imgs = it.get("images");
        if (imgs instanceof List<?> list2 && !list2.isEmpty()) {
            Object first = list2.get(0);
            return first == null ? "" : String.valueOf(first);
        }
        String single = str(it, "imageUrl", "productImage");
        return single == null ? "" : single;
    }

    private static String resolveStoreName(Map<String, Object> it) {
        Object storeObj = it.get("storeLocation");
        if (storeObj instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> store = (Map<String, Object>) storeObj;
            String name = esc(str(store, "storeName", "name"));
            if (!name.isEmpty()) return name;
        }
        String line = esc(str(it, "storeLocationLine"));
        if (!line.isEmpty()) {
            int comma = line.indexOf(',');
            return comma > 0 ? line.substring(0, comma) : line;
        }
        return "-";
    }

    private static String resolveAddressOrStoreLine(Map<String, Object> it, String delOptRaw) {
        String opt = delOptRaw == null ? "" : delOptRaw.trim().toUpperCase(Locale.ROOT);
        if ("HOME_DELIVERY".equals(opt)) {
            String addrLine = esc(str(it, "deliveryAddressLine"));
            if (!addrLine.isEmpty()) return addrLine;
            @SuppressWarnings("unchecked")
            Map<String, Object> addrObj = (Map<String, Object>) it.get("productDeliveryAddress");
            if (addrObj != null) return joinAddress(addrObj);
            return "-";
        }
        if ("STORE_PICKUP".equals(opt)) {
            String storeLine = esc(str(it, "storeLocationLine"));
            if (!storeLine.isEmpty()) return storeLine;
            Object storeObj = it.get("storeLocation");
            if (storeObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> store = (Map<String, Object>) storeObj;
                String addr = esc(str(store, "storeAddress", "address"));
                String name = esc(str(store, "storeName", "name"));
                if (!name.isEmpty() || !addr.isEmpty()) {
                    return (name.isEmpty() ? "" : name) + (addr.isEmpty() ? "" : (name.isEmpty() ? "" : ", ") + addr);
                }
            }
            return "-";
        }
        return "-";
    }

    private static String joinAddress(Map<String, Object> addrObj) {
        String line1 = esc(str(addrObj, "street", "line1", "address1"));
        String city = esc(str(addrObj, "city"));
        String state = esc(str(addrObj, "state", "region"));
        String zip = esc(str(addrObj, "zipCode", "postalCode", "zip"));
        String line = "";
        if (!line1.isEmpty()) line += line1;
        String cs = (city + (state.isEmpty() ? "" : (city.isEmpty() ? "" : ", ") + state) + (zip.isEmpty() ? "" : " " + zip)).trim();
        if (!cs.isEmpty()) line += (line.isEmpty() ? "" : ", ") + cs;
        return line;
    }

    private static String currency(BigDecimal v) {
        if (v == null) return "-";
        return "$" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static BigDecimal parseAmount(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            String cleaned = s.replaceAll("[^0-9.\\-]", "");
            if (cleaned.isBlank()) return null;
            try {
                return new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);
            } catch (Exception ignore) {
                return null;
            }
        }
    }

    private static BigDecimal sumOrCompute(List<Map<String, Object>> items, String totalKey, String perKeyA, String perKeyB) {
        if (items == null || items.isEmpty()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sum = BigDecimal.ZERO;
        for (Map<String, Object> it : items) {
            BigDecimal total = money(it, totalKey);
            if (total == null) {
                int qty = intVal(it, "productQuantity", "quantity", "Quantity", "qty");
                BigDecimal per = money(it, perKeyA, perKeyB);
                if (per != null && qty > 0) total = per.multiply(BigDecimal.valueOf(qty));
            }
            if (total != null) sum = sum.add(total);
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal sumByDeliveryOption(List<Map<String, Object>> items, String opt, String... valueKeys) {
        if (items == null || items.isEmpty()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sum = BigDecimal.ZERO;
        for (Map<String, Object> it : items) {
            String d = esc(str(it, "productDeliveryOption", "deliveryOption"));
            if (!opt.equalsIgnoreCase(d)) continue;
            BigDecimal v = money(it, valueKeys);
            if (v != null) sum = sum.add(v);
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                         : v.setScale(2, RoundingMode.HALF_UP);
    }

//    private static String esc(String s) { return s == null ? "" : s; }
    
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;")
                .replace("<","&lt;")
                .replace(">","&gt;")
                .replace("\"","&quot;")
                .replace("'","&#39;");
    }

    
    
    
    private static String safe(String s) { return s == null ? "" : s; }

    private static Object val(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v != null) return v;
        }
        return null;
    }

    private static String str(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v != null) return String.valueOf(v);
        }
        return "";
    }

    private static int intVal(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v == null) continue;
            if (v instanceof Number) return ((Number) v).intValue();
            try { return Integer.parseInt(String.valueOf(v)); } catch (Exception ignore) {}
        }
        return 0;
    }

    private static BigDecimal money(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v == null) continue;
            if (v instanceof BigDecimal) return ((BigDecimal) v).setScale(2, RoundingMode.HALF_UP);
            if (v instanceof Number) return BigDecimal.valueOf(((Number) v).doubleValue()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal parsed = parseAmount(String.valueOf(v));
            if (parsed != null) return parsed;
        }
        return null;
    }

    private static LocalDate parseLocalDate(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDate) return (LocalDate) v;
        try { return LocalDate.parse(String.valueOf(v)); } catch (Exception ignore) { return null; }
    }

    private static String fmtDate(Object v) {
        if (v == null) return "-";
        if (v instanceof LocalDate) return DATE_FMT.format((LocalDate) v);
        try {
            LocalDate d = LocalDate.parse(String.valueOf(v));
            return DATE_FMT.format(d);
        } catch (Exception ignore) {
            return esc(String.valueOf(v));
        }
    }

    private static int deriveWeeks(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) return 0;
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        return Math.max((int) Math.ceil(days / 7.0), 1);
    }

//    private static String ensureAbsoluteUrl(String url) {
//        if (url == null || url.isBlank()) return "";
//        String u = url.trim();
//        if (u.startsWith("http://") || u.startsWith("https://")) return u;
//        return "http://localhost:8080/" + u.replaceFirst("^/+", "");
//    }
    
    private String ensureAbsoluteUrl(String url) {
        if (url == null || url.isBlank()) return "";
        String u = url.trim();
        if (u.startsWith("http://") || u.startsWith("https://")) return u;
        return appBaseUrl.replaceAll("/+$","") + "/" + u.replaceFirst("^/+", "");
    }

    private static String toDeliveryLabel(String v) {
        if (v == null) return "-";
        String s = v.trim().toUpperCase(Locale.ROOT);
        if ("HOME_DELIVERY".equals(s)) return "Home Delivery";
        if ("STORE_PICKUP".equals(s)) return "Store Pickup";
        return s;
    }

    private static String joinStore(StoreLocation s) {
        String name = s != null ? safe(s.getName()) : "";
        String addr = s != null ? safe(s.getAddress()) : "";
        if (name.isEmpty() && addr.isEmpty()) return "-";
        return addr.isEmpty() ? name : (name.isEmpty() ? addr : (name + ", " + addr));
    }
    
    private static String joinDeliveryAddress(RentalOrderItem it) {
        if (it == null || it.getDeliveryAddress() == null) return "-";
        var a = it.getDeliveryAddress();
        String line1 = safe(a.getStreet());
        String city  = safe(a.getCity());
        String state = safe(a.getState());
        String zip   = safe(a.getZipCode());
        String cs = (city + (state.isEmpty() ? "" : (city.isEmpty() ? "" : ", ") + state) + (zip.isEmpty() ? "" : " " + zip)).trim();
        return (line1.isEmpty() ? "" : line1) + (cs.isEmpty() ? "" : (line1.isEmpty() ? "" : ", ") + cs);
    }
}


//=================================================

//package com.rental.service;
//
//import com.rental.entity.Driver;
//import com.rental.entity.RentalOrder;
//import com.rental.entity.RentalOrderItem;
//import com.rental.entity.Role;
//import com.rental.entity.StoreLocation;
//import com.rental.entity.User;
//import com.rental.enums.DeliveryOption;
//import jakarta.mail.MessagingException;
//import jakarta.mail.internet.MimeMessage;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.core.io.ByteArrayResource;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.nio.charset.StandardCharsets;
//import java.time.LocalDate;
//import java.time.Year;
//import java.time.format.DateTimeFormatter;
//import java.time.temporal.ChronoUnit;
//import java.util.*;
//
///**
// * EmailService renders order emails and embeds images inline via CID
// * (with URL fallbacks) to improve deliverability across clients.
// */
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
//    @Value("${application.email}")
//    private String applicationEmail;
//    
//    @Value("${customer.orders.email}")
//    private String customerOrdersEmail;
//
//    private static final DateTimeFormatter DATE_FMT =
//            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US);
//
//    // -------------------------------------------------------------------------
//    // Public API
//    // -------------------------------------------------------------------------
//
//    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify?token=" + token;
//        String subject = "Email Verification - WheelAssist Rental";
//        String htmlContent =
//                "<p>Welcome to WheelAssist Rental!</p>" +
//                "<p>To complete your registration, please verify your email address by clicking the link below:</p>" +
//                "<p><a href=\"" + link + "\">" + link + "</a></p>" +
//                "<p>If you did not create an account with us, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
//        String subject = "Password Reset Request - WheelAssist Rental";
//        String htmlContent =
//                "<p>We received a request to reset your password for your WheelAssist Rental account.</p>" +
//                "<p>Reset your password using the link below:</p>" +
//                "<p><a href=\"" + link + "\">" + link + "</a></p>" +
//                "<p>This link is valid for a limited time. If you did not request a password reset, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
//        String fullMessage =
//                "<p><strong>New contact form submission</strong></p>" +
//                "<p><strong>Name:</strong> " + esc(name) + "<br>" +
//                "<strong>Email:</strong> " + esc(email) + "<br>" +
//                "<strong>Subject:</strong> " + esc(subject) + "<br>" +
//                "<strong>Message:</strong><br>" + esc(messageBody) + "</p>";
//        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + esc(subject), fullMessage);
//    }
//
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
//        String subject = "Verify your new email address - WheelAssist Rental";
//        String htmlContent =
//                "<p>You updated your email address for your WheelAssist Rental account. Please verify it using the link below:</p>" +
//                "<p><a href=\"" + link + "\">" + link + "</a></p>" +
//                "<p>If you didn't request this change, contact our support team immediately.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    /**
//     * Order confirmation email (rich HTML).
//     */
//    public void sendOrderConfirmationEmail(
//            String recipientEmail,
//            RentalOrder order,
//            List<Map<String, Object>> items,
//            BigDecimal totalDeliveryCharge,
//            BigDecimal totalSecurityDeposit,
//            DeliveryOption deliveryOptionHint,
//            StoreLocation storeLocationHint,
//            Driver firstAssignedDriver) {
//
//        String subject = "WheelAssist Rental – Order #" + order.getId() + " confirmed";
//        User u = order.getUser();
//        String customerName = safe(u != null ? u.getFirstName() : null);
//
//        StringBuilder html = new StringBuilder();
//        html.append("<div style=\"font-family:Arial,sans-serif;max-width:1100px;margin:auto;\">");
//        html.append("<h2 style=\"color:#2d3748;\">Order Confirmation</h2>");
//        html.append("<p>Hello ").append(esc(customerName)).append(",</p>");
//        html.append("<p>Thank you for your order. Your rental is confirmed.</p>");
//        html.append("<p><strong>Order ID:</strong> ").append(order.getId()).append("<br>");
//        html.append("<strong>Placed on:</strong> ").append(DATE_FMT.format(LocalDate.now())).append("</p>");
//
//        // Items
//        html.append("<h3 style=\"color:#2d3748;margin-top:24px;\">Order Items</h3>");
//        html.append("<div style=\"overflow:auto;\">");
//        html.append("<table style=\"border-collapse:collapse;width:100%;min-width:1200px;font-size:14px;\">");
//        html.append("<thead><tr style=\"background:#f7fafc;\">")
//            .append(th("Product"))
//            .append(th("Category"))
//            .append(th("Qty"))
//            .append(th("Rental Start"))
//            .append(th("Rental End"))
//            .append(th("Delivery Option"))
//            .append(th("Store Name"))
//            .append(th("Delivery Address / Store"))
//            .append(th("Time Slot"))
//            .append(th("Delivery Charge"))
//            .append(th("Distance (mi)"))
//            .append(th("Total Delivery Charge"))
//            .append(th("Weekly Charge"))
//            .append(th("Weeks"))
//            .append(th("Total Weekly Charge"))
//            .append(th("Deposit"))
//            .append(th("Total Deposit"))
//            .append(th("Total"))
//            .append("</tr></thead><tbody>");
//
//        if (items != null && !items.isEmpty()) {
//            for (Map<String, Object> it : items) {
//                html.append("<tr>");
//
//                // Product + image
//                String productName = esc(str(it, "productName", "name", "title"));
//                String productImage = resolveFirstImage(it);
//                if (!productImage.isEmpty()) {
//                    html.append(tdProductWithImage(productImage, productName));
//                } else {
//                    html.append(td(productName, "min-width:180px;"));
//                }
//
//                // Category
//                String productCategory = esc(str(it, "productCategory", "category", "productCategoryName", "categoryName"));
//                html.append(td(productCategory.isEmpty() ? "-" : productCategory));
//
//                // Qty
//                int qty = intVal(it, "productQuantity", "quantity", "Quantity", "qty");
//                html.append(tdCenter(qty > 0 ? String.valueOf(qty) : "-"));
//
//                // Dates
//                html.append(td(fmtDate(val(it, "productRentalDate", "rentalDate", "startDate"))));
//                html.append(td(fmtDate(val(it, "productReturnDate", "returnDate", "endDate"))));
//
//                // Delivery option
//                String delOptRaw = esc(str(it, "productDeliveryOption", "deliveryOption"));
//                String delLabel = toDeliveryLabel(delOptRaw);
//                html.append(td(delLabel));
//
//                // Store name
//                String storeName = resolveStoreName(it);
//                html.append(td(storeName));
//
//                // Address/store line
//                String addrLine = resolveAddressOrStoreLine(it, delOptRaw);
//                html.append(td(addrLine, "min-width:200px;"));
//
//                // Time slot
//                String slot = esc(str(it,
//                        "productDeliveryTimeSlotLabel",
//                        "deliveryTimeSlotLabel",
//                        "timeSlotLabel",
//                        "slot",
//                        "productPickupTimeSlotLabel",
//                        "pickupTimeSlotLabel"));
//                html.append(td(slot.isEmpty() ? "-" : slot));
//
//                // Delivery charges
//                BigDecimal perDelivery = money(it, "productDeliveryCharge", "deliveryPerUnit");
//                html.append(tdRight(perDelivery == null ? "-" : currency(perDelivery)));
//
//                String miles = esc(str(it, "productDistanceMiles", "distanceMiles"));
//                html.append(tdRight(miles.isEmpty() ? "-" : miles));
//
//                BigDecimal totalDelivery = money(it, "productTotalDeliveryCharge");
//                if (totalDelivery == null && perDelivery != null && qty > 0) {
//                    totalDelivery = perDelivery.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
//                }
//                html.append(tdRight(totalDelivery == null ? "-" : currency(totalDelivery)));
//
//                // Weekly
//                BigDecimal weeklyPer = money(it, "productWeeklyCharge", "weeklyPerUnit");
//                html.append(tdRight(weeklyPer == null ? "-" : currency(weeklyPer)));
//
//                int weeks = intVal(it, "productRentalWeeks", "rentalWeeks", "weeks");
//                if (weeks <= 0) {
//                    weeks = deriveWeeks(
//                            parseLocalDate(val(it, "productRentalDate", "rentalDate", "startDate")),
//                            parseLocalDate(val(it, "productReturnDate", "returnDate", "endDate")));
//                }
//                html.append(tdCenter(weeks > 0 ? String.valueOf(weeks) : "-"));
//
//                BigDecimal totalWeekly = money(it, "productTotalWeeklyCharge");
//                if (totalWeekly == null && weeklyPer != null && qty > 0) {
//                    totalWeekly = weeklyPer.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
//                }
//                html.append(tdRight(totalWeekly == null ? "-" : currency(totalWeekly)));
//
//                // Deposit
//                BigDecimal depositPer = money(it, "productSecurityDeposit", "depositPerUnit");
//                html.append(tdRight(depositPer == null ? "-" : currency(depositPer)));
//
//                BigDecimal totalDepositLine = money(it, "productTotalSecurityDeposit");
//                if (totalDepositLine == null && depositPer != null && qty > 0) {
//                    totalDepositLine = depositPer.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
//                }
//                html.append(tdRight(totalDepositLine == null ? "-" : currency(totalDepositLine)));
//
//                // Line final total
//                BigDecimal lineTotal = money(it, "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
//                html.append("<td style=\"border:1px solid #e2e8f0;padding:8px;font-weight:600;text-align:right;\">")
//                    .append(lineTotal == null ? "-" : currency(lineTotal)).append("</td>");
//
//                html.append("</tr>");
//            }
//        }
//        html.append("</tbody></table>");
//        html.append("</div>");
//
//        // Calculation details
//        html.append("<h4 style=\"color:#2d3748;margin-top:16px;\">Calculation Details</h4>");
//        html.append("<div style=\"overflow:auto;\">");
//        html.append("<table style=\"border-collapse:collapse;width:100%;min-width:900px;font-size:13px;\">");
//        html.append("<thead><tr style=\"background:#edf2f7;\">")
//            .append(th("Product"))
//            .append(th("Product Price"))
//            .append(th("Product Total Price"))
//            .append(th("Product Total Rental Amount"))
//            .append(th("Product Final Rental Amount"))
//            .append("</tr></thead><tbody>");
//        if (items != null && !items.isEmpty()) {
//            for (Map<String, Object> it : items) {
//                String name = esc(str(it, "productName", "name"));
//                int qty = intVal(it, "productQuantity", "quantity", "Quantity", "qty");
//
//                BigDecimal price = money(it, "productPrice", "price");
//                BigDecimal totalAmount = money(it, "productTotalAmount", "totalAmount");
//                if (price == null) {
//                    if (totalAmount != null && qty > 0) {
//                        price = totalAmount.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);
//                    } else {
//                        BigDecimal finalLine = money(it, "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
//                        if (finalLine != null && qty > 0) {
//                            price = finalLine.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);
//                        }
//                    }
//                }
//                if (totalAmount == null && price != null && qty > 0) {
//                    totalAmount = price.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
//                }
//
//                BigDecimal weeklyPer = money(it, "productWeeklyCharge", "weeklyPerUnit");
//                BigDecimal depositPer = money(it, "productSecurityDeposit", "depositPerUnit");
//                BigDecimal deliveryPer = money(it, "productDeliveryCharge", "deliveryPerUnit");
//                BigDecimal totalRentalAmount = money(it, "productTotalRentalAmount");
//                if (totalRentalAmount == null && qty > 0) {
//                    BigDecimal per = nz(weeklyPer).add(nz(depositPer)).add(nz(deliveryPer));
//                    if (per.signum() != 0) {
//                        totalRentalAmount = per.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
//                    }
//                }
//
//                BigDecimal finalLine = money(it, "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
//
//                html.append("<tr>");
//                html.append(td(name));
//                html.append(tdRight(price == null ? "-" : currency(price)));
//                html.append(tdRight(totalAmount == null ? "-" : currency(totalAmount)));
//                html.append(tdRight(totalRentalAmount == null ? "-" : currency(totalRentalAmount)));
//                html.append(tdRight(finalLine == null ? "-" : currency(finalLine)));
//                html.append("</tr>");
//            }
//        }
//        html.append("</tbody></table>");
//        html.append("</div>");
//
//        // Totals and pay-now
//        BigDecimal totalWeeklyChargeBD = sumOrCompute(items, "productTotalWeeklyCharge", "productWeeklyCharge", "weeklyPerUnit");
//        BigDecimal totalSecurityDepositBD = totalSecurityDeposit != null
//                ? totalSecurityDeposit
//                : sumOrCompute(items, "productTotalSecurityDeposit", "productSecurityDeposit", "depositPerUnit");
//        BigDecimal totalDeliveryChargeBD = totalDeliveryCharge != null
//                ? totalDeliveryCharge
//                : sumOrCompute(items, "productTotalDeliveryCharge", "productDeliveryCharge", "deliveryPerUnit");
//
//        BigDecimal homeDeliveryAmount = sumByDeliveryOption(items, "HOME_DELIVERY", "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
//        BigDecimal storePickupAmount = sumByDeliveryOption(items, "STORE_PICKUP", "productRentalFinalPrice", "FinalPrice", "lineFinalPrice", "productTotalCost");
//
//        boolean consent = Boolean.TRUE.equals(order.getCardOnFileConsent());
//        BigDecimal storePickupDepositNow = sumByDeliveryOption(items, "STORE_PICKUP", "productTotalSecurityDeposit");
//        if (storePickupDepositNow == null || storePickupDepositNow.signum() == 0) {
//            storePickupDepositNow = sumByDeliveryOption(items, "STORE_PICKUP", "productSecurityDeposit", "depositPerUnit");
//        }
//        storePickupDepositNow = nz(storePickupDepositNow);
//
//        BigDecimal totalPayNowForStorePickup = consent ? storePickupDepositNow : nz(storePickupAmount);
//        BigDecimal totalDueAtPickupForStorePickup = nz(storePickupAmount)
//                .subtract(totalPayNowForStorePickup)
//                .max(BigDecimal.ZERO)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        BigDecimal fullTotal = nz(homeDeliveryAmount).add(nz(storePickupAmount)).setScale(2, RoundingMode.HALF_UP);
//        BigDecimal payNow = nz(homeDeliveryAmount).add(nz(totalPayNowForStorePickup)).setScale(2, RoundingMode.HALF_UP);
//
//        html.append("<div style=\"margin-top:16px;padding-top:12px;border-top:1px solid #e2e8f0;font-size:14px;\">");
//        html.append("<div><strong>Total Weekly Charge:</strong> ").append(currency(totalWeeklyChargeBD)).append("</div>");
//        html.append("<div><strong>Total Security Deposit:</strong> ").append(currency(totalSecurityDepositBD)).append("</div>");
//        if (totalDeliveryChargeBD.signum() != 0) {
//            html.append("<div><strong>Total Delivery Charge:</strong> ").append(currency(totalDeliveryChargeBD)).append("</div>");
//        }
//        if (homeDeliveryAmount.signum() != 0) {
//            html.append("<div><strong>Home Delivery Amount:</strong> ").append(currency(homeDeliveryAmount)).append("</div>");
//        }
//        if (storePickupAmount.signum() != 0) {
//            html.append("<div><strong>Store Pickup Amount:</strong> ").append(currency(storePickupAmount)).append("</div>");
//            html.append("<div><strong>Pay Now for Store Pickup:</strong> ").append(currency(totalPayNowForStorePickup)).append("</div>");
//            html.append("<div><strong>Due at Pickup:</strong> ").append(currency(totalDueAtPickupForStorePickup)).append("</div>");
//        }
//        html.append("<div><strong>Total Amount:</strong> ").append(currency(fullTotal)).append("</div>");
//        html.append("<div style=\"font-size:16px;font-weight:700;color:#22543d;\">Pay Now: ").append(currency(payNow)).append("</div>");
//        html.append("<div style=\"font-size:12px;color:#718096;margin-top:8px;\">")
//            .append(consent
//                ? "You have opted to pay only the deposit for store pickup. Remaining amount is due at pickup."
//                : "You will pay the full amount for store pickup items now.")
//            .append("</div>");
//        html.append("</div>");
//
//        html.append("<div style=\"margin-top:24px;font-size:13px;color:#4a5568;\">")
//            .append("Manage your order: <a href=\"").append(customerOrdersEmail).append("/my-orders\">My Orders</a><br>")
//            .append("For help, reply to this email or contact <a href=\"mailto:")
//            .append(supportEmail).append("\">").append(supportEmail).append("</a><br>")
//            .append("&copy; ").append(Year.now()).append(" WheelAssist Rental")
//            .append("</div>");
//        html.append("</div>");
//
//        sendHtmlEmail(recipientEmail, subject, html.toString());
//    }
//
//    // ------------------- Driver assignment emails -------------------
//
//    /**
//     * Legacy/simple driver mail (kept for backward compatibility).
//     */
//    public void sendDriverAssignmentEmail(String driverEmail, RentalOrder order, User customer) {
//        String subject = "New Delivery Assignment – Order #" + order.getId();
//
//        StringBuilder sb = new StringBuilder();
//        sb.append("WheelAssist Rental\n")
//          .append("New Delivery Assignment\n\n")
//          .append("Order ID: ").append(order.getId()).append("\n")
//          .append("Customer: ").append(safe(customer != null ? customer.getFirstName() : null))
//          .append(" ").append(safe(customer != null ? customer.getLastName() : null)).append("\n")
//          .append("Contact:  ").append(safe(customer != null ? customer.getEmail() : null)).append("\n\n")
//          .append("This is an automated message.\n");
//        sendPlainEmail(driverEmail, subject, sb.toString());
//    }
//
//    /**
//     * Detailed HTML driver assignment email listing pickup origin, items and drop-off.
//     */
//    public void sendDriverAssignmentEmail(Driver driver,
//                                         RentalOrder order,
//                                         List<RentalOrderItem> items) {
//        if (driver == null || driver.getEmail() == null || order == null) return;
//
//        // Basic customer details
//        User customer = order.getUser();
//        String customerName  = (customer != null)
//                ? (safe(customer.getFirstName()) + " " + safe(customer.getLastName())).trim()
//                : "";
//        String customerEmail = customer != null ? safe(customer.getEmail()) : "";
//
//        String subject = "Delivery Assignment – Order #" + order.getId();
//
//        StringBuilder html = new StringBuilder();
//        html.append("<div style=\"font-family:Arial,sans-serif;max-width:900px;margin:auto;\">");
//        html.append("<h2 style=\"color:#2d3748;margin-bottom:6px;\">New Delivery Assignment</h2>");
//        html.append("<div style=\"color:#4a5568;margin-bottom:16px;\">")
//            .append("<div><b>Order ID:</b> ").append(order.getId()).append("</div>")
//            .append("<div><b>Driver:</b> ").append(esc(safe(driver.getFirstName())))
//            .append(" ").append(esc(safe(driver.getLastName()))).append("</div>")
//            .append("<div><b>Customer:</b> ").append(esc(customerName)).append("</div>")
//            .append("<div><b>Customer Email:</b> ").append(esc(customerEmail)).append("</div>")
//            .append("</div>");
//
//        // Task list table
//        html.append("<h3 style=\"color:#2d3748;margin:12px 0 8px;\">Stops & Items</h3>");
//        html.append("<div style=\"overflow:auto;\">");
//        html.append("<table style=\"border-collapse:collapse;width:100%;min-width:820px;font-size:14px;\">")
//            .append("<thead><tr style=\"background:#edf2f7;\">")
//            .append(th("Pickup From"))
//            .append(th("Deliver To"))
//            .append(th("Window / Date"))
//            .append(th("Item"))
//            .append(th("Qty"))
//            .append(th("Barcodes"))
//            .append("</tr></thead><tbody>");
//
//        if (items != null && !items.isEmpty()) {
//            for (RentalOrderItem it : items) {
//                // Determine pickup origin
//                String pickupFrom;
//                StoreLocation origin = it.getStoreLocation();
//                if (origin != null) {
//                    pickupFrom = esc(joinStore(origin));
//                } else {
//                    pickupFrom = "Warehouse / TBD (see dispatcher)";
//                }
//
//                // Determine drop-off
//                String deliverTo;
//                if (it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY && it.getDeliveryAddress() != null) {
//                    deliverTo = esc(joinDeliveryAddress(it));
//                } else if (it.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//                    deliverTo = "Customer pickup at store";
//                } else {
//                    deliverTo = "-";
//                }
//
//                // Time window / date
//                String slot = safe(it.getDeliveryTimeSlotLabel());
//                String when = (it.getRentalDate() != null ? DATE_FMT.format(it.getRentalDate()) : "-");
//                String window = (slot.isBlank() ? when : (when + " · " + slot));
//
//                // Item details
//                String itemName = it.getProduct() != null ? safe(it.getProduct().getName()) : "Item";
//                String qty = String.valueOf(it.getQuantity());
//
//                // Barcodes
//                StringBuilder code = new StringBuilder();
//                if (it.getDispatchBarcode() != null && !it.getDispatchBarcode().isBlank()) {
//                    code.append("<div><b>Dispatch:</b> ").append(esc(it.getDispatchBarcode())).append("</div>");
//                }
//                if (it.getPickupBarcode() != null && !it.getPickupBarcode().isBlank()) {
//                    code.append("<div><b>Pickup:</b> ").append(esc(it.getPickupBarcode())).append("</div>");
//                }
//                if (it.getReturnBarcode() != null && !it.getReturnBarcode().isBlank()) {
//                    code.append("<div><b>Return:</b> ").append(esc(it.getReturnBarcode())).append("</div>");
//                }
//                if (code.length() == 0) code.append("-");
//
//                html.append("<tr>")
//                    .append(td(pickupFrom))
//                    .append(td(deliverTo))
//                    .append(td(window))
//                    .append(td(esc(itemName)))
//                    .append(tdCenter(qty))
//                    .append(td(code.toString()))
//                    .append("</tr>");
//            }
//        } else {
//            html.append("<tr><td colspan=\"6\" style=\"border:1px solid #e2e8f0;padding:10px;\">No items found on this assignment.</td></tr>");
//        }
//
//        html.append("</tbody></table></div>");
//
//        // Optional admin link
//        if (adminFrontendUrl != null && !adminFrontendUrl.isBlank()) {
//            html.append("<div style=\"margin-top:14px;color:#4a5568;font-size:13px;\">")
//                .append("Open in admin: ")
//                .append("<a href=\"").append(adminFrontendUrl).append("/orders/").append(order.getId()).append("\">")
//                .append("Order #").append(order.getId()).append("</a>")
//                .append("</div>");
//        }
//
//        html.append("<div style=\"margin-top:16px;font-size:12px;color:#718096;\">")
//            .append("This is an automated assignment. Contact dispatch if pickup origin is marked as TBD.")
//            .append("</div>");
//
//        html.append("</div>");
//
//        sendHtmlEmail(driver.getEmail(), subject, html.toString());
//    }
//
//    // ------------------- Barcode + Proof emails -------------------
//
//    public void sendStorePickupBarcodeEmailToCustomer(User customer, RentalOrderItem item, String barcodeImageUrl) {
//        sendStorePickupBarcodeEmailToCustomer(customer, item, barcodeImageUrl, null);
//    }
//
//    public void sendStorePickupBarcodeEmailToCustomer(User customer, RentalOrderItem item, String barcodeImageUrl, byte[] inlinePng) {
//        String subject = "Your pickup barcode – Order #" + item.getRentalOrder().getId();
//        String cid = "pickup_" + item.getId();
//        StringBuilder html = new StringBuilder();
//        html.append("<p>Hello ").append(esc(customer != null ? customer.getFirstName() : "")).append(",</p>")
//            .append("<p>Your item is ready for pickup. Show this barcode at the store.</p>")
//            .append("<p><strong>Order:</strong> #").append(item.getRentalOrder().getId()).append("<br/>")
//            .append("<strong>Item:</strong> ").append(esc(item.getProduct() != null ? item.getProduct().getName() : "Item")).append("</p>");
//
//        if (inlinePng != null && inlinePng.length > 0) {
//            html.append("<p><img src=\"cid:").append(cid).append("\" alt=\"Pickup Barcode\"/></p>");
//        } else if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
//            html.append("<p><img src=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\" alt=\"Pickup Barcode\"/></p>");
//        } else {
//            html.append("<p><i>No barcode image available</i></p>");
//        }
//        if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
//            html.append("<p>If you can't see the image, open this link: ")
//                .append("<a href=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\">barcode</a></p>");
//        }
//        html.append("<p>Thanks,<br/>WheelAssist Rental</p>");
//
//        if (inlinePng != null && inlinePng.length > 0) {
//            sendHtmlEmailWithInline(customer.getEmail(), subject, html.toString(), cid, inlinePng, "image/png");
//        } else {
//            sendHtmlEmail(customer.getEmail(), subject, html.toString());
//        }
//    }
//
//    public void sendOutForDeliveryEmailWithReturnBarcode(User customer, RentalOrderItem item, String barcodeImageUrl) {
//        sendOutForDeliveryEmailWithReturnBarcode(customer, item, barcodeImageUrl, null);
//    }
//
//    public void sendOutForDeliveryEmailWithReturnBarcode(User customer, RentalOrderItem item, String barcodeImageUrl, byte[] inlinePng) {
//        String subject = "Your delivery is on the way – Return barcode inside (Order #" + item.getRentalOrder().getId() + ")";
//        String cid = "return_" + item.getId();
//        StringBuilder html = new StringBuilder();
//        html.append("<p>Hello ").append(esc(customer != null ? customer.getFirstName() : "")).append(",</p>")
//            .append("<p>Your item is out for delivery. Keep this barcode safe for returning the item.</p>")
//            .append("<p><strong>Order:</strong> #").append(item.getRentalOrder().getId()).append("<br/>")
//            .append("<strong>Item:</strong> ").append(esc(item.getProduct() != null ? item.getProduct().getName() : "Item")).append("</p>");
//
//        if (inlinePng != null && inlinePng.length > 0) {
//            html.append("<p><img src=\"cid:").append(cid).append("\" alt=\"Return Barcode\"/></p>");
//        } else if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
//            html.append("<p><img src=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\" alt=\"Return Barcode\"/></p>");
//        }
//        if (barcodeImageUrl != null && !barcodeImageUrl.isBlank()) {
//            html.append("<p>If you can't see the image, open this link: ")
//                .append("<a href=\"").append(ensureAbsoluteUrl(barcodeImageUrl)).append("\">barcode</a></p>");
//        }
//        html.append("<p>Thanks,<br/>WheelAssist Rental</p>");
//
//        if (inlinePng != null && inlinePng.length > 0) {
//            sendHtmlEmailWithInline(customer.getEmail(), subject, html.toString(), cid, inlinePng, "image/png");
//        } else {
//            sendHtmlEmail(customer.getEmail(), subject, html.toString());
//        }
//    }
//
//    // ---------- Proof photos: Inline + URL fallback ----------
//
//    public void sendPickupProofEmail(User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
//        sendProofEmail("Pickup Proof Photos", "pickup", customer, item, imageUrls, inlineImages);
//    }
//
//    public void sendDeliveryProofEmail(User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
//        sendProofEmail("Delivery Proof Photos", "delivery", customer, item, imageUrls, inlineImages);
//    }
//
//    public void sendReturnProofEmail(User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
//        sendProofEmail("Return Proof Photos", "return", customer, item, imageUrls, inlineImages);
//    }
//
//    private void sendProofEmail(String title, String cidPrefix, User customer, RentalOrderItem item, List<String> imageUrls, List<byte[]> inlineImages) {
//        String subject = title + " – Order #" + item.getRentalOrder().getId();
//
//        StringBuilder html = new StringBuilder();
//        html.append("<div style=\"font-family:Arial,sans-serif;max-width:900px;margin:auto;\">");
//        html.append("<h3 style=\"color:#2d3748;\">").append(esc(title)).append("</h3>");
//        html.append("<p>Hello ").append(esc(customer != null ? customer.getFirstName() : "")).append(",</p>");
//        html.append("<p>Below are the proof photos for your rental item.</p>");
//        html.append("<p><strong>Order:</strong> #").append(item.getRentalOrder().getId())
//            .append("<br/><strong>Item:</strong> ").append(esc(item.getProduct() != null ? item.getProduct().getName() : "Item"))
//            .append("</p>");
//
//        Map<String, byte[]> cidMap = new LinkedHashMap<>();
//        List<String> links = imageUrls != null ? imageUrls : Collections.emptyList();
//        int count = Math.max(links.size(), inlineImages != null ? inlineImages.size() : 0);
//
//        if (count == 0) {
//            html.append("<p><i>No images available.</i></p>");
//        } else {
//            html.append("<div style=\"display:flex;flex-wrap:wrap;gap:8px;\">");
//            for (int i = 0; i < count; i++) {
//                String cid = cidPrefix + "_" + item.getId() + "_" + i;
//                byte[] data = (inlineImages != null && i < inlineImages.size()) ? inlineImages.get(i) : null;
//                String url = (links != null && i < links.size()) ? links.get(i) : null;
//
//                if (data != null && data.length > 0) {
//                    cidMap.put(cid, data);
//                    html.append("<div style=\"width:180px;height:180px;border:1px solid #e2e8f0;border-radius:6px;display:flex;align-items:center;justify-content:center;overflow:hidden;\">")
//                        .append("<img src=\"cid:").append(cid).append("\" alt=\"").append(esc(title)).append("\" style=\"max-width:100%;max-height:100%;\"/>")
//                        .append("</div>");
//                } else if (url != null && !url.isBlank()) {
//                    html.append("<div style=\"width:180px;height:180px;border:1px solid #e2e8f0;border-radius:6px;display:flex;align-items:center;justify-content:center;overflow:hidden;\">")
//                        .append("<img src=\"").append(ensureAbsoluteUrl(url)).append("\" alt=\"").append(esc(title)).append("\" style=\"max-width:100%;max-height:100%;\"/>")
//                        .append("</div>");
//                }
//            }
//            html.append("</div>");
//
//            // URL fallback list
//            if (!links.isEmpty()) {
//                html.append("<div style=\"margin-top:10px;font-size:13px;color:#4a5568;\">")
//                    .append("<div>If images are blocked, use these links:</div><ul>");
//                for (String u : links) {
//                    if (u != null && !u.isBlank()) {
//                        String abs = ensureAbsoluteUrl(u);
//                        html.append("<li><a href=\"").append(abs).append("\">").append(abs).append("</a></li>");
//                    }
//                }
//                html.append("</ul></div>");
//            }
//        }
//
//        html.append("<p>Thanks,<br/>WheelAssist Rental</p>");
//        html.append("</div>");
//
//        if (!cidMap.isEmpty()) {
//            sendHtmlEmailWithMultipleInlines(customer.getEmail(), subject, html.toString(), cidMap, "image/jpeg");
//        } else {
//            sendHtmlEmail(customer.getEmail(), subject, html.toString());
//        }
//    }
//
//    // ------------------- Due date reminder -------------------
//
//    public void sendDueDateReminderEmail(String toEmail, RentalOrderItem item) {
//        if (toEmail == null || item == null) return;
//
//        String productName = (item.getProduct() != null && item.getProduct().getName() != null)
//                ? item.getProduct().getName()
//                : "your rental item";
//        LocalDate due = item.getReturnDate();
//
//        String subject = "Reminder: Rental due on " + (due != null ? due : "upcoming date");
//        String html = """
//                <div style="font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:1.5">
//                  <p>Hi,</p>
//                  <p>This is a friendly reminder that your rental will be due soon.</p>
//                  <ul>
//                    <li><b>Item:</b> %s</li>
//                    <li><b>Due date:</b> %s</li>
//                    <li><b>Quantity:</b> %d</li>
//                  </ul>
//                  <p>Please ensure it’s ready for return or extension before the due date.</p>
//                  <p>Thank you,<br/>Rental Support</p>
//                </div>
//                """.formatted(productName, due != null ? due.toString() : "-", item.getQuantity());
//
//        try {
//            MimeMessage msg = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(msg, true, StandardCharsets.UTF_8.name());
//            helper.setTo(toEmail);
//            helper.setFrom(applicationEmail);
//            helper.setSubject(subject);
//            helper.setText(html, true);
//            mailSender.send(msg);
//        } catch (Exception ex) {
//            System.err.println("Failed to send due date reminder: " + ex.getMessage());
//        }
//    }
//
//    // -------------------------------------------------------------------------
//    // Mail senders
//    // -------------------------------------------------------------------------
//
//    private void sendPlainEmail(String toAddress, String subject, String textBody) {
//        try {
//            MimeMessage msg = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
//            helper.setFrom(applicationEmail);
//            helper.setTo(toAddress);
//            helper.setSubject(subject);
//            helper.setText(textBody, false);
//            mailSender.send(msg);
//        } catch (MessagingException e) {
//            System.err.println("Failed to send email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//
//    private void sendHtmlEmail(String toAddress, String subject, String html) {
//        try {
//            MimeMessage mimeMessage = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
//            helper.setFrom(applicationEmail);
//            helper.setTo(toAddress);
//            helper.setSubject(subject);
//            helper.setText(html, true);
//            mailSender.send(mimeMessage);
//        } catch (MessagingException e) {
//            System.err.println("Failed to send email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//
//    private void sendHtmlEmailWithInline(String toAddress, String subject, String html, String cid, byte[] data, String contentType) {
//        try {
//            MimeMessage mimeMessage = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
//            helper.setFrom(applicationEmail);
//            helper.setTo(toAddress);
//            helper.setSubject(subject);
//            helper.setText(html, true);
//            helper.addInline(cid, new ByteArrayResource(data), contentType != null ? contentType : "application/octet-stream");
//            mailSender.send(mimeMessage);
//        } catch (MessagingException e) {
//            System.err.println("Failed to send inline email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//
//    private void sendHtmlEmailWithMultipleInlines(String toAddress, String subject, String html, Map<String, byte[]> cidToBytes, String contentTypeHint) {
//        try {
//            MimeMessage mimeMessage = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
//            helper.setFrom(applicationEmail);
//            helper.setTo(toAddress);
//            helper.setSubject(subject);
//            helper.setText(html, true);
//
//            String contentType = (contentTypeHint == null || contentTypeHint.isBlank()) ? "image/jpeg" : contentTypeHint;
//            for (Map.Entry<String, byte[]> e : cidToBytes.entrySet()) {
//                if (e.getValue() != null && e.getValue().length > 0) {
//                    helper.addInline(e.getKey(), new ByteArrayResource(e.getValue()), contentType);
//                }
//            }
//            mailSender.send(mimeMessage);
//        } catch (MessagingException e) {
//            System.err.println("Failed to send multi-inline email to " + toAddress + " with subject '" + subject + "': " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//
//    // -------------------------------------------------------------------------
//    // Helpers
//    // -------------------------------------------------------------------------
//
//    private String generateFrontendLink(Set<Role> roles) {
//        if (roles != null && roles.contains(Role.ADMIN)) {
//            return adminFrontendUrl;
//        }
//        return userFrontendUrl;
//    }
//
//    private static String th(String text) {
//        return "<th style=\"border:1px solid #e2e8f0;padding:8px;text-align:left;\">" + esc(text) + "</th>";
//    }
//
//    private static String td(String text) { return td(text, null); }
//
//    private static String td(String text, String extraStyle) {
//        String style = "border:1px solid #e2e8f0;padding:8px;" + (extraStyle != null ? extraStyle : "");
//        return "<td style=\"" + style + "\">" + (text == null || text.isEmpty() ? "-" : text) + "</td>";
//    }
//
//    private static String tdCenter(String text) {
//        return "<td style=\"border:1px solid #e2e8f0;padding:8px;text-align:center;\">" +
//                (text == null || text.isEmpty() ? "-" : text) + "</td>";
//    }
//
//    private static String tdRight(String text) {
//        return "<td style=\"border:1px solid #e2e8f0;padding:8px;text-align:right;\">" +
//                (text == null || text.isEmpty() ? "-" : text) + "</td>";
//    }
//
//    private static String tdProductWithImage(String imageUrl, String name) {
//        return "<td style=\"border:1px solid #e2e8f0;padding:8px;min-width:180px;\">" +
//                "<div style=\"display:flex;align-items:center;gap:8px;\">" +
//                "<img src=\"" + esc(imageUrl) + "\" alt=\"" + esc(name) + "\" style=\"width:40px;height:40px;object-fit:cover;border-radius:4px;\"/>" +
//                "<span>" + esc(name) + "</span>" +
//                "</div></td>";
//    }
//
//    private static String resolveFirstImage(Map<String, Object> it) {
//        Object imgs = it.get("productImages");
//        if (imgs instanceof List<?> list && !list.isEmpty()) {
//            Object first = list.get(0);
//            return first == null ? "" : String.valueOf(first);
//        }
//        imgs = it.get("images");
//        if (imgs instanceof List<?> list2 && !list2.isEmpty()) {
//            Object first = list2.get(0);
//            return first == null ? "" : String.valueOf(first);
//        }
//        String single = str(it, "imageUrl", "productImage");
//        return single == null ? "" : single;
//    }
//
//    private static String resolveStoreName(Map<String, Object> it) {
//        Object storeObj = it.get("storeLocation");
//        if (storeObj instanceof Map) {
//            @SuppressWarnings("unchecked")
//            Map<String, Object> store = (Map<String, Object>) storeObj;
//            String name = esc(str(store, "storeName", "name"));
//            if (!name.isEmpty()) return name;
//        }
//        String line = esc(str(it, "storeLocationLine"));
//        if (!line.isEmpty()) {
//            int comma = line.indexOf(',');
//            return comma > 0 ? line.substring(0, comma) : line;
//        }
//        return "-";
//    }
//
//    private static String resolveAddressOrStoreLine(Map<String, Object> it, String delOptRaw) {
//        String opt = delOptRaw == null ? "" : delOptRaw.trim().toUpperCase(Locale.ROOT);
//        if ("HOME_DELIVERY".equals(opt)) {
//            String addrLine = esc(str(it, "deliveryAddressLine"));
//            if (!addrLine.isEmpty()) return addrLine;
//            @SuppressWarnings("unchecked")
//            Map<String, Object> addrObj = (Map<String, Object>) it.get("productDeliveryAddress");
//            if (addrObj != null) return joinAddress(addrObj);
//            return "-";
//        }
//        if ("STORE_PICKUP".equals(opt)) {
//            String storeLine = esc(str(it, "storeLocationLine"));
//            if (!storeLine.isEmpty()) return storeLine;
//            Object storeObj = it.get("storeLocation");
//            if (storeObj instanceof Map) {
//                @SuppressWarnings("unchecked")
//                Map<String, Object> store = (Map<String, Object>) storeObj;
//                String addr = esc(str(store, "storeAddress", "address"));
//                String name = esc(str(store, "storeName", "name"));
//                if (!name.isEmpty() || !addr.isEmpty()) {
//                    return (name.isEmpty() ? "" : name) + (addr.isEmpty() ? "" : (name.isEmpty() ? "" : ", ") + addr);
//                }
//            }
//            return "-";
//        }
//        return "-";
//    }
//
//    private static String joinAddress(Map<String, Object> addrObj) {
//        String line1 = esc(str(addrObj, "street", "line1", "address1"));
//        String city = esc(str(addrObj, "city"));
//        String state = esc(str(addrObj, "state", "region"));
//        String zip = esc(str(addrObj, "zipCode", "postalCode", "zip"));
//        String line = "";
//        if (!line1.isEmpty()) line += line1;
//        String cs = (city + (state.isEmpty() ? "" : (city.isEmpty() ? "" : ", ") + state) + (zip.isEmpty() ? "" : " " + zip)).trim();
//        if (!cs.isEmpty()) line += (line.isEmpty() ? "" : ", ") + cs;
//        return line;
//    }
//
//    private static String currency(BigDecimal v) {
//        if (v == null) return "-";
//        return "$" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
//    }
//
//    private static BigDecimal parseAmount(String s) {
//        if (s == null || s.isBlank()) return null;
//        try {
//            return new BigDecimal(s).setScale(2, RoundingMode.HALF_UP);
//        } catch (Exception e) {
//            String cleaned = s.replaceAll("[^0-9.\\-]", "");
//            if (cleaned.isBlank()) return null;
//            try {
//                return new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);
//            } catch (Exception ignore) {
//                return null;
//            }
//        }
//    }
//
//    private static BigDecimal sumOrCompute(List<Map<String, Object>> items, String totalKey, String perKeyA, String perKeyB) {
//        if (items == null || items.isEmpty()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
//        BigDecimal sum = BigDecimal.ZERO;
//        for (Map<String, Object> it : items) {
//            BigDecimal total = money(it, totalKey);
//            if (total == null) {
//                int qty = intVal(it, "productQuantity", "quantity", "Quantity", "qty");
//                BigDecimal per = money(it, perKeyA, perKeyB);
//                if (per != null && qty > 0) total = per.multiply(BigDecimal.valueOf(qty));
//            }
//            if (total != null) sum = sum.add(total);
//        }
//        return sum.setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private static BigDecimal sumByDeliveryOption(List<Map<String, Object>> items, String opt, String... valueKeys) {
//        if (items == null || items.isEmpty()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
//        BigDecimal sum = BigDecimal.ZERO;
//        for (Map<String, Object> it : items) {
//            String d = esc(str(it, "productDeliveryOption", "deliveryOption"));
//            if (!opt.equalsIgnoreCase(d)) continue;
//            BigDecimal v = money(it, valueKeys);
//            if (v != null) sum = sum.add(v);
//        }
//        return sum.setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private static BigDecimal nz(BigDecimal v) {
//        return v == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
//                         : v.setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private static String esc(String s) { return s == null ? "" : s; }
//    private static String safe(String s) { return s == null ? "" : s; }
//
//    private static Object val(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v != null) return v;
//        }
//        return null;
//    }
//
//    private static String str(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v != null) return String.valueOf(v);
//        }
//        return "";
//    }
//
//    private static int intVal(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v == null) continue;
//            if (v instanceof Number) return ((Number) v).intValue();
//            try { return Integer.parseInt(String.valueOf(v)); } catch (Exception ignore) {}
//        }
//        return 0;
//    }
//
//    private static BigDecimal money(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v == null) continue;
//            if (v instanceof BigDecimal) return ((BigDecimal) v).setScale(2, RoundingMode.HALF_UP);
//            if (v instanceof Number) return BigDecimal.valueOf(((Number) v).doubleValue()).setScale(2, RoundingMode.HALF_UP);
//            BigDecimal parsed = parseAmount(String.valueOf(v));
//            if (parsed != null) return parsed;
//        }
//        return null;
//    }
//
//    private static LocalDate parseLocalDate(Object v) {
//        if (v == null) return null;
//        if (v instanceof LocalDate) return (LocalDate) v;
//        try { return LocalDate.parse(String.valueOf(v)); } catch (Exception ignore) { return null; }
//    }
//
//    private static String fmtDate(Object v) {
//        if (v == null) return "-";
//        if (v instanceof LocalDate) return DATE_FMT.format((LocalDate) v);
//        try {
//            LocalDate d = LocalDate.parse(String.valueOf(v));
//            return DATE_FMT.format(d);
//        } catch (Exception ignore) {
//            return esc(String.valueOf(v));
//        }
//    }
//
//    private static int deriveWeeks(LocalDate from, LocalDate to) {
//        if (from == null || to == null || to.isBefore(from)) return 0;
//        long days = ChronoUnit.DAYS.between(from, to) + 1;
//        return Math.max((int) Math.ceil(days / 7.0), 1);
//    }
//
//    private static String ensureAbsoluteUrl(String url) {
//        if (url == null || url.isBlank()) return "";
//        if (url.startsWith("http://") || url.startsWith("https://")) return url;
//        return "http://localhost:8080/" + url.replaceFirst("^/+", "");
//    }
//
//    private static String toDeliveryLabel(String v) {
//        if (v == null) return "-";
//        String s = v.trim().toUpperCase(Locale.ROOT);
//        if ("HOME_DELIVERY".equals(s)) return "Home Delivery";
//        if ("STORE_PICKUP".equals(s)) return "Store Pickup";
//        return s;
//    }
//
//    private static String joinStore(StoreLocation s) {
//        String name = s != null ? safe(s.getName()) : "";
//        String addr = s != null ? safe(s.getAddress()) : "";
//        if (name.isEmpty() && addr.isEmpty()) return "-";
//        return addr.isEmpty() ? name : (name.isEmpty() ? addr : (name + ", " + addr));
//    }
//
//    private static String joinDeliveryAddress(RentalOrderItem it) {
//        if (it == null || it.getDeliveryAddress() == null) return "-";
//        var a = it.getDeliveryAddress();
//        String line1 = safe(a.getStreet());
//        String city  = safe(a.getCity());
//        String state = safe(a.getState());
//        String zip   = safe(a.getZipCode());
//        String cs = (city + (state.isEmpty() ? "" : (city.isEmpty() ? "" : ", ") + state) + (zip.isEmpty() ? "" : " " + zip)).trim();
//        return (line1.isEmpty() ? "" : line1) + (cs.isEmpty() ? "" : (line1.isEmpty() ? "" : ", ") + cs);
//    }
//}
    