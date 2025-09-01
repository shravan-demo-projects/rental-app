package com.rental.service;

import com.rental.entity.*;
import com.rental.enums.DeliveryOption;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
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

    @Value("${application.email}")
    private String applicationEmail;

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US);

    /* ==========================
       Public email entry points
       ========================== */

    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify?token=" + token;
        String subject = "Email Verification - WheelAssist Rental";
        String htmlContent =
                "<p>Welcome to WheelAssist Rental!</p>" +
                "<p>To complete your registration, please verify your email address by clicking the button below:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify Email</a>" +
                "<p style=\"margin-top:15px;\">If you did not create an account with us, please ignore this email.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
        sendHtmlEmail(to, subject, htmlContent);
    }

    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
        String subject = "Password Reset Request - WheelAssist Rental";
        String htmlContent =
                "<p>We received a request to reset your password for your WheelAssist Rental account.</p>" +
                "<p>To reset your password, please click the button below:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#2196F3;color:white;text-decoration:none;border-radius:5px;\">Reset Password</a>" +
                "<p style=\"margin-top:15px;\">This link is valid for a limited time. If you did not request a password reset, please ignore this email.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
        sendHtmlEmail(to, subject, htmlContent);
    }

    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
        String fullMessage =
                "<p><strong>You have received a new contact form submission from the WheelAssist Rental website.</strong></p>" +
                "<p><strong>Name:</strong> " + esc(name) + "<br>" +
                "<strong>Email:</strong> " + esc(email) + "<br>" +
                "<strong>Subject:</strong> " + esc(subject) + "<br>" +
                "<strong>Message:</strong><br>" + esc(messageBody) + "</p>" +
                "<p>Please address this issue promptly.</p>";
        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + esc(subject), fullMessage);
    }

    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
        String subject = "Verify your new email address - WheelAssist Rental";
        String htmlContent =
                "<p>You've recently updated your email address for your WheelAssist Rental account. Please verify it by clicking the button below:</p>" +
                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify New Email</a>" +
                "<p style=\"margin-top:15px;\">If you didn't request this change, please contact our support team immediately.</p>" +
                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
        sendHtmlEmail(to, subject, htmlContent);
    }

    /** Customer order confirmation */
    public void sendOrderConfirmationEmail(
            String recipientEmail,
            RentalOrder order,
            List<Map<String, Object>> items,
            BigDecimal totalDeliveryCharge,
            BigDecimal totalSecurityDeposit,
            DeliveryOption deliveryOptionHint,
            StoreLocation storeLocationHint,
            Driver firstAssignedDriver) {

        String subject = "WheelAssist Rental – Order #" + order.getId() + " confirmed (paid)";
        StringBuilder sb = new StringBuilder();
        sb.append("WheelAssist Rental\n")
          .append("Order Confirmation\n\n");

        User u = order.getUser();
        sb.append("Hello ").append(safe(u != null ? u.getFirstName() : null)).append(",\n\n")
          .append("Thanks for your order! Your payment was successful and your rental is confirmed.\n")
          .append("Order ID: ").append(order.getId()).append("\n")
          .append("Placed on: ").append(DATE_FMT.format(LocalDate.now())).append("\n\n");

        sb.append("Items\n")
          .append("----------------------------------------------------------------------------------------------------\n")
          .append(pad("Item", 28)).append("  ")
          .append(pad("Qty", 3)).append("  ")
          .append(pad("From \u2192 To", 23)).append("  ")
          .append(pad("Type", 6)).append("  ")
          .append(pad("Weekly/u", 10)).append("  ")
          .append(pad("Deposit/u", 10)).append("  ")
          .append(pad("Deliv/u", 8)).append("  ")
          .append(pad("Line Total", 12)).append("\n")
          .append("----------------------------------------------------------------------------------------------------\n");

        BigDecimal weeklyTotal = BigDecimal.ZERO;
        BigDecimal depositTotal = BigDecimal.ZERO;
        BigDecimal deliveryTotal = BigDecimal.ZERO;
        BigDecimal lineGrand = BigDecimal.ZERO;

        boolean usedExternalItems = (items != null && !items.isEmpty());

        if (usedExternalItems) {
            for (Map<String, Object> it : items) {
                renderUserLineFromMap(sb, it);

                int qty = intVal(it, "quantity", "Quantity");
                BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productWeeklyCharge");
                BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
                BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
                BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost", "productRentalFinalPrice");

                if (weeklyPerUnit != null) {
                    weeklyTotal = weeklyTotal.add(weeklyPerUnit.multiply(BigDecimal.valueOf(qty)));
                }
                if (depositPerUnit != null) {
                    depositTotal = depositTotal.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
                }
                if (deliveryPerUnit != null) {
                    deliveryTotal = deliveryTotal.add(deliveryPerUnit.multiply(BigDecimal.valueOf(qty)));
                }
                if (lineFinalPrice != null) {
                    lineGrand = lineGrand.add(lineFinalPrice);
                }
            }
        } else if (order.getRentalOrderItems() != null) {
            for (RentalOrderItem rio : order.getRentalOrderItems()) {
                renderUserLineFromEntity(sb, rio);

                int qty = rio.getQuantity() != null ? rio.getQuantity() : 0;
                if (rio.getSecurityDeposit() != null) {
                    depositTotal = depositTotal.add(rio.getSecurityDeposit());
                }
                if (rio.getRentalPrice() != null) {
                    lineGrand = lineGrand.add(rio.getRentalPrice());
                }
            }
        }

        sb.append("----------------------------------------------------------------------------------------------------\n");

        BigDecimal paidNow = nz(order.getAmountPaidAtCheckout());
        BigDecimal total   = (order.getTotalCost() != null ? order.getTotalCost() : lineGrand)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal dueLater = total.subtract(paidNow).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        sb.append("Summary\n");
        if (weeklyTotal.signum() != 0) {
            sb.append("  Weekly charges total:   ").append(m(weeklyTotal)).append("\n");
        }
        sb.append("  Security deposits:      ").append(m(nz(totalSecurityDeposit))).append("\n");
        if (nz(totalDeliveryCharge).signum() != 0) {
            sb.append("  Delivery charges:       ").append(m(nz(totalDeliveryCharge))).append("\n");
        }
        sb.append("  ---------------------\n")
          .append("  Total (order):          ").append(m(total)).append("\n")
          .append("  Paid now:               ").append(m(paidNow)).append("   \u2705\n");
        if (dueLater.signum() > 0) {
            sb.append("  Due at pickup:          ").append(m(dueLater)).append("\n");
        }
        sb.append("\n")
          .append("Manage your order: ").append(userFrontendUrl).append("/my-orders\n")
          .append("Need help? Reply to this email or contact ").append(supportEmail).append("\n\n")
          .append("\u00A9 ").append(Year.now()).append(" WheelAssist Rental\n");

        sendPlainEmail(recipientEmail, subject, sb.toString());
    }

    /** Driver assignment (delivery) */
    public void sendDriverAssignmentEmail(String driverEmail, RentalOrder order, User customer) {
        String subject = "New Delivery Assignment – Order #" + order.getId();

        StringBuilder sb = new StringBuilder();
        sb.append("WheelAssist Rental\n")
          .append("New Delivery Assignment\n\n")
          .append("Order ID: ").append(order.getId()).append("\n")
          .append("Customer: ").append(safe(customer != null ? customer.getFirstName() : null))
          .append(" ").append(safe(customer != null ? customer.getLastName() : null)).append("\n")
          .append("Contact:  ").append(safe(customer != null ? customer.getEmail() : null)).append("\n\n")
          .append("Items to Deliver (Home Delivery)\n")
          .append("-------------------------------------------------------------------------------------------\n")
          .append(pad("Item", 28)).append("  ")
          .append(pad("Qty", 3)).append("  ")
          .append(pad("From \u2192 To", 23)).append("  ")
          .append(pad("Slot", 14)).append("  ")
          .append("Address\n")
          .append("-------------------------------------------------------------------------------------------\n");

        if (order.getRentalOrderItems() != null) {
            for (RentalOrderItem rio : order.getRentalOrderItems()) {
                if (rio.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) continue;

                String itemName = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
                String slot = safe(rio.getDeliveryTimeSlotLabel());
                String addr = addressLine(rio);

                sb.append(pad(truncate(itemName, 28), 28)).append("  ")
                  .append(pad(String.valueOf(rio.getQuantity()), 3)).append("  ")
                  .append(pad(dateRange(rio.getRentalDate(), rio.getReturnDate()), 23)).append("  ")
                  .append(pad(truncate(slot, 14), 14)).append("  ")
                  .append(safe(addr)).append("\n");
            }
        }

        sb.append("-------------------------------------------------------------------------------------------\n\n")
          .append("View assignments: ").append(adminFrontendUrl).append("/driver/assignments\n")
          .append("This is an automated message. Please do not reply.\n\n")
          .append("\u00A9 ").append(Year.now()).append(" WheelAssist Rental\n");

        sendPlainEmail(driverEmail, subject, sb.toString());
    }

    /** Store pickup barcode (customer) */
    public void sendStorePickupBarcodeEmailToCustomer(User customer, RentalOrderItem item, String barcodeImageUrl) {
        String subject = "Your pickup barcode – Order #" + item.getRentalOrder().getId();

        String html =
                "<p>Hello " + esc(customer != null ? customer.getFirstName() : "") + ",</p>" +
                "<p>Your item is ready for pickup. Show this barcode at the store.</p>" +
                "<p><strong>Order:</strong> #" + item.getRentalOrder().getId() + "<br/>" +
                "<strong>Item:</strong> " + esc(item.getProduct() != null ? item.getProduct().getName() : "Item") + "<br/>" +
                "<strong>Pickup code:</strong> " + esc(item.getPickupBarcode() != null ? item.getPickupBarcode() : "") + "</p>" +
                (barcodeImageUrl != null && !barcodeImageUrl.isBlank()
                        ? "<p><img src=\"" + barcodeImageUrl + "\" alt=\"Pickup Barcode\"/></p>"
                        : "") +
                "<p>Thanks,<br/>WheelAssist Rental</p>";
        sendHtmlEmail(customer.getEmail(), subject, html);
    }

    /** Out-for-delivery: notify customer & include return barcode */
    public void sendOutForDeliveryEmailWithReturnBarcode(User customer, RentalOrderItem item, String barcodeImageUrl) {
        String subject = "Your delivery is on the way – Return barcode inside (Order #" + item.getRentalOrder().getId() + ")";

        String html =
                "<p>Hello " + esc(customer != null ? customer.getFirstName() : "") + ",</p>" +
                "<p>Your item is out for delivery. Keep this barcode safe for returning the item.</p>" +
                "<p><strong>Order:</strong> #" + item.getRentalOrder().getId() + "<br/>" +
                "<strong>Item:</strong> " + esc(item.getProduct() != null ? item.getProduct().getName() : "Item") + "<br/>" +
                "<strong>Return code:</strong> " + esc(item.getReturnBarcode() != null ? item.getReturnBarcode() : "") + "</p>" +
                (barcodeImageUrl != null && !barcodeImageUrl.isBlank()
                        ? "<p><img src=\"" + barcodeImageUrl + "\" alt=\"Return Barcode\"/></p>"
                        : "") +
                "<p>Thanks,<br/>WheelAssist Rental</p>";
        sendHtmlEmail(customer.getEmail(), subject, html);
    }

    /** Due date reminder (3 days prior) */
    public void sendDueDateReminderEmail(String to, RentalOrderItem item) {
        String subject = "Reminder: Pickup scheduled in 3 days (Order #" + item.getRentalOrder().getId() + ")";
        String body =
                "Hello,\n\n" +
                "This is a friendly reminder that your rental item is due for pickup/return in 3 days.\n\n" +
                "Order: #" + item.getRentalOrder().getId() + "\n" +
                "Item: " + (item.getProduct() != null ? item.getProduct().getName() : "Item") + "\n" +
                "Return Date: " + dateSafe(item.getReturnDate()) + "\n\n" +
                "Thank you,\nWheelAssist Rental";
        sendPlainEmail(to, subject, body);
    }

    /* ======= NEW: convenience wrappers to match existing calls in your service ======= */

    public void sendStorePickupBarcodeEmail(User customer, RentalOrderItem item) {
        // wrapper for compatibility
        sendStorePickupBarcodeEmailToCustomer(customer, item, null);
    }

    public void sendOutForDeliveryEmailWithBarcode(User customer, RentalOrderItem item) {
        // wrapper for compatibility
        sendOutForDeliveryEmailWithReturnBarcode(customer, item, null);
    }

    /* ======= NEW: return pickup notifications ======= */

    public void sendReturnPickupAssignmentEmail(String driverEmail, RentalOrderItem item, User customer) {
        String subject = "Return Pickup Assignment – Order #" + item.getRentalOrder().getId();

        StringBuilder sb = new StringBuilder();
        sb.append("WheelAssist Rental\n")
          .append("Return Pickup Assignment\n\n")
          .append("Order ID: ").append(item.getRentalOrder().getId()).append("\n")
          .append("Customer: ").append(customer != null ? (customer.getFirstName() + " " + customer.getLastName()) : "-").append("\n")
          .append("Contact:  ").append(customer != null ? customer.getEmail() : "-").append("\n")
          .append("Item:     ").append(item.getProduct() != null ? item.getProduct().getName() : "Item").append("\n")
          .append("Return date: ").append(dateSafe(item.getReturnDate())).append("\n")
          .append("Pickup slot: ").append(item.getReturnPickupSlotLabel() != null ? item.getReturnPickupSlotLabel() : "-").append("\n")
          .append("Address:  ").append(addressLine(item) != null ? addressLine(item) : "-").append("\n\n")
          .append("This is an automated message.");
        sendPlainEmail(driverEmail, subject, sb.toString());
    }

    public void sendReturnPickupScheduledEmail(String to, RentalOrderItem item) {
        String subject = "Return pickup scheduled – Order #" + item.getRentalOrder().getId();
        String body =
                "Hello,\n\n" +
                "We scheduled your return pickup.\n\n" +
                "Order: #" + item.getRentalOrder().getId() + "\n" +
                "Item: " + (item.getProduct() != null ? item.getProduct().getName() : "Item") + "\n" +
                "Return date: " + dateSafe(item.getReturnDate()) + "\n" +
                "Pickup slot: " + (item.getReturnPickupSlotLabel() != null ? item.getReturnPickupSlotLabel() : "-") + "\n\n" +
                "Thank you,\nWheelAssist Rental";
        sendPlainEmail(to, subject, body);
    }

    /* =================
       Email send helpers
       ================= */

    private void sendPlainEmail(String toAddress, String subject, String textBody) {
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
            helper.setFrom(supportEmail);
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

    /* =========================
       Formatting / safe helpers
       ========================= */

    private String generateFrontendLink(Set<Role> roles) {
        if (roles != null && roles.contains(Role.ADMIN)) {
            return adminFrontendUrl;
        }
        return userFrontendUrl;
    }

    private static String esc(String s) { return s == null ? "" : s; }
    private static String safe(String s) { return s == null ? "" : s; }

    private static String pad(String s, int width) {
        if (s == null) s = "";
        return String.format(Locale.ROOT, "%-" + width + "s", s);
    }

    private static String truncate(String s, int n) {
        if (s == null) return "";
        return (s.length() <= n) ? s : s.substring(0, n);
    }

    private static String m(BigDecimal v) {
        if (v == null) return "-";
        return "$" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                         : v.setScale(2, RoundingMode.HALF_UP);
    }

    private static String dateRange(LocalDate from, LocalDate to) {
        String a = (from == null) ? "?" : DATE_FMT.format(from);
        String b = (to == null) ? "?"   : DATE_FMT.format(to);
        return a + " \u2192 " + b;
    }

    private static String dateSafe(LocalDate d) {
        return (d == null) ? "-" : DATE_FMT.format(d);
    }

    private static String addressLine(RentalOrderItem rio) {
        if (rio == null || rio.getDeliveryAddress() == null) return null;
        DeliveryAddress a = rio.getDeliveryAddress();
        StringBuilder sb = new StringBuilder();
        if (a.getStreet() != null && !a.getStreet().isBlank()) sb.append(a.getStreet());
        String cityStateZip = "";
        if (a.getCity() != null && !a.getCity().isBlank()) cityStateZip += a.getCity();
        if (a.getState() != null && !a.getState().isBlank()) {
            if (!cityStateZip.isEmpty()) cityStateZip += ", ";
            cityStateZip += a.getState();
        }
        if (a.getZipCode() != null && !a.getZipCode().isBlank()) {
            if (!cityStateZip.isEmpty()) cityStateZip += " ";
            cityStateZip += a.getZipCode();
        }
        if (!cityStateZip.isEmpty()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(cityStateZip);
        }
        return sb.toString().trim();
    }

    private static void renderUserLineFromMap(StringBuilder sb, Map<String, Object> it) {
        String name = str(it, "productName", "ProductName");
        int qty     = intVal(it, "quantity", "Quantity");
        LocalDate from = dateVal(it, "rentalDate", "productRentalDate");
        LocalDate to   = dateVal(it, "returnDate", "productReturnDate");
        String delOpt  = str(it, "deliveryOption", "productDeliveryOption");
        String delShort = (delOpt == null)
                ? "-"
                : (delOpt.equalsIgnoreCase("HOME_DELIVERY") ? "Home"
                   : (delOpt.equalsIgnoreCase("STORE_PICKUP") ? "Pickup" : delOpt));

        BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productWeeklyCharge");
        BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
        BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
        BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost", "productRentalFinalPrice");

        sb.append(pad(truncate(name, 28), 28)).append("  ")
          .append(pad(String.valueOf(qty), 3)).append("  ")
          .append(pad(dateRange(from, to), 23)).append("  ")
          .append(pad(delShort, 6)).append("  ")
          .append(pad(m(weeklyPerUnit), 10)).append("  ")
          .append(pad(m(depositPerUnit), 10)).append("  ")
          .append(pad(m(deliveryPerUnit), 8)).append("  ")
          .append(pad(m(lineFinalPrice), 12)).append("\n");

        String timeSlot = str(it, "timeSlotLabel", "deliveryTimeSlotLabel", "productDeliveryTimeSlotLabel");
        String addressLine = str(it, "deliveryAddressLine");
        String storeLine   = str(it, "storeLocationLine");
        if (timeSlot != null || addressLine != null || storeLine != null) {
            sb.append("    ");
            boolean printed = false;
            if (timeSlot != null) {
                sb.append("Slot: ").append(timeSlot);
                printed = true;
            }
            if (addressLine != null) {
                if (printed) sb.append(" | ");
                sb.append("Addr: ").append(addressLine);
                printed = true;
            }
            if (storeLine != null) {
                if (printed) sb.append(" | ");
                sb.append("Pickup: ").append(storeLine);
            }
            sb.append("\n");
        }
    }

    private static void renderUserLineFromEntity(StringBuilder sb, RentalOrderItem rio) {
        String name = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
        int qty = rio.getQuantity() != null ? rio.getQuantity() : 0;
        LocalDate from = rio.getRentalDate();
        LocalDate to   = rio.getReturnDate();
        String delShort = (rio.getDeliveryOption() == null)
                ? "-"
                : (rio.getDeliveryOption() == DeliveryOption.HOME_DELIVERY ? "Home" : "Pickup");

        BigDecimal depositPerUnit = null;
        if (rio.getSecurityDeposit() != null && qty > 0) {
            depositPerUnit = rio.getSecurityDeposit()
                    .divide(new BigDecimal(qty), 2, RoundingMode.HALF_UP);
        }

        BigDecimal lineFinalPrice = rio.getRentalPrice();

        sb.append(pad(truncate(name, 28), 28)).append("  ")
          .append(pad(String.valueOf(qty), 3)).append("  ")
          .append(pad(dateRange(from, to), 23)).append("  ")
          .append(pad(delShort, 6)).append("  ")
          .append(pad("-", 10)).append("  ")
          .append(pad(m(depositPerUnit), 10)).append("  ")
          .append(pad("-", 8)).append("  ")
          .append(pad(m(lineFinalPrice), 12)).append("\n");

        String slot = safe(rio.getDeliveryTimeSlotLabel());
        String addr = addressLine(rio);
        if (!slot.isEmpty() || (addr != null && !addr.isEmpty())) {
            sb.append("    ");
            boolean printed = false;
            if (!slot.isEmpty()) {
                sb.append("Slot: ").append(slot);
                printed = true;
            }
            if (addr != null && !addr.isEmpty()) {
                if (printed) sb.append(" | ");
                sb.append("Addr: ").append(addr);
            }
            sb.append("\n");
        }
    }

    private static String str(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v != null) return String.valueOf(v);
        }
        return null;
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
            if (v instanceof BigDecimal) {
                return ((BigDecimal) v).setScale(2, RoundingMode.HALF_UP);
            }
            if (v instanceof Number) {
                return BigDecimal.valueOf(((Number) v).doubleValue()).setScale(2, RoundingMode.HALF_UP);
            }
            try {
                return new BigDecimal(String.valueOf(v)).setScale(2, RoundingMode.HALF_UP);
            } catch (Exception ignore) {}
        }
        return null;
    }

    private static LocalDate dateVal(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v == null) continue;
            if (v instanceof LocalDate) return (LocalDate) v;
            try { return LocalDate.parse(String.valueOf(v)); } catch (Exception ignore) {}
        }
        return null;
    }
}



//package com.rental.service;
//
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//
//import jakarta.mail.MessagingException;
//import jakarta.mail.internet.MimeMessage;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.Year;
//import java.time.format.DateTimeFormatter;
//import java.util.List;
//import java.util.Locale;
//import java.util.Map;
//import java.util.Set;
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
//    @Value("${application.email}")
//    private String applicationEmail;
//
//    private static final DateTimeFormatter DATE_FMT =
//            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US);
//
//    /* ==========================
//       Public email entry points
//       ========================== */
//
//    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify?token=" + token;
//        String subject = "Email Verification - WheelAssist Rental";
//        String htmlContent =
//                "<p>Welcome to WheelAssist Rental!</p>" +
//                "<p>To complete your registration, please verify your email address by clicking the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify Email</a>" +
//                "<p style=\"margin-top:15px;\">If you did not create an account with us, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
//        String subject = "Password Reset Request - WheelAssist Rental";
//        String htmlContent =
//                "<p>We received a request to reset your password for your WheelAssist Rental account.</p>" +
//                "<p>To reset your password, please click the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#2196F3;color:white;text-decoration:none;border-radius:5px;\">Reset Password</a>" +
//                "<p style=\"margin-top:15px;\">This link is valid for a limited time. If you did not request a password reset, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
//        String fullMessage =
//                "<p><strong>You have received a new contact form submission from the WheelAssist Rental website.</strong></p>" +
//                "<p><strong>Name:</strong> " + esc(name) + "<br>" +
//                "<strong>Email:</strong> " + esc(email) + "<br>" +
//                "<strong>Subject:</strong> " + esc(subject) + "<br>" +
//                "<strong>Message:</strong><br>" + esc(messageBody) + "</p>" +
//                "<p>Please address this issue promptly.</p>";
//        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + esc(subject), fullMessage);
//    }
//
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
//        String subject = "Verify your new email address - WheelAssist Rental";
//        String htmlContent =
//                "<p>You've recently updated your email address for your WheelAssist Rental account. Please verify it by clicking the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify New Email</a>" +
//                "<p style=\"margin-top:15px;\">If you didn't request this change, please contact our support team immediately.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    /**
//     * Order confirmation email for customer.
//     * `items` lines are maps generated in service; we also have a fallback on entity values.
//     */
//    public void sendOrderConfirmationEmail(
//            String recipientEmail,
//            RentalOrder order,
//            List<Map<String, Object>> items,
//            BigDecimal totalDeliveryCharge,
//            BigDecimal totalSecurityDeposit,
//            DeliveryOption deliveryOptionHint,
//            StoreLocation storeLocationHint,
//            Driver firstAssignedDriver
//    ) {
//        String subject = "WheelAssist Rental – Order #" + order.getId() + " confirmed (paid)";
//
//        StringBuilder sb = new StringBuilder();
//        sb.append("WheelAssist Rental\n")
//          .append("Order Confirmation\n\n");
//
//        User u = order.getUser();
//        sb.append("Hello ").append(safe(u != null ? u.getFirstName() : null)).append(",\n\n")
//          .append("Thanks for your order! Your payment was successful and your rental is confirmed.\n")
//          .append("Order ID: ").append(order.getId()).append("\n")
//          .append("Placed on: ").append(DATE_FMT.format(LocalDate.now())).append("\n\n");
//
//        sb.append("Items\n")
//          .append("----------------------------------------------------------------------------------------------------\n")
//          .append(pad("Item", 28)).append("  ")
//          .append(pad("Qty", 3)).append("  ")
//          .append(pad("From \u2192 To", 23)).append("  ")
//          .append(pad("Type", 6)).append("  ")
//          .append(pad("Weekly/u", 10)).append("  ")
//          .append(pad("Deposit/u", 10)).append("  ")
//          .append(pad("Deliv/u", 8)).append("  ")
//          .append(pad("Line Total", 12)).append("\n")
//          .append("----------------------------------------------------------------------------------------------------\n");
//
//        BigDecimal weeklyTotal = BigDecimal.ZERO;
//        BigDecimal depositTotal = BigDecimal.ZERO;
//        BigDecimal deliveryTotal = BigDecimal.ZERO;
//        BigDecimal lineGrand = BigDecimal.ZERO;
//
//        boolean usedExternalItems = (items != null && !items.isEmpty());
//
//        if (usedExternalItems) {
//            for (Map<String, Object> it : items) {
//                renderUserLineFromMap(sb, it);
//
//                int qty = intVal(it, "quantity", "Quantity");
//                BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productWeeklyCharge");
//                BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
//                BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
//                BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost", "productRentalFinalPrice");
//
//                if (weeklyPerUnit != null) {
//                    weeklyTotal = weeklyTotal.add(weeklyPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//                if (depositPerUnit != null) {
//                    depositTotal = depositTotal.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//                if (deliveryPerUnit != null) {
//                    deliveryTotal = deliveryTotal.add(deliveryPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//                if (lineFinalPrice != null) {
//                    lineGrand = lineGrand.add(lineFinalPrice);
//                }
//            }
//        } else if (order.getRentalOrderItems() != null) {
//            for (RentalOrderItem rio : order.getRentalOrderItems()) {
//                renderUserLineFromEntity(sb, rio);
//
//                int qty = rio.getQuantity() != null ? rio.getQuantity() : 0;
//                if (rio.getSecurityDeposit() != null) {
//                    depositTotal = depositTotal.add(rio.getSecurityDeposit());
//                }
//                if (rio.getRentalPrice() != null) {
//                    lineGrand = lineGrand.add(rio.getRentalPrice());
//                }
//            }
//        }
//
//        sb.append("----------------------------------------------------------------------------------------------------\n");
//
//        BigDecimal paidNow = nz(order.getAmountPaidAtCheckout());
//        BigDecimal total   = (order.getTotalCost() != null ? order.getTotalCost() : lineGrand)
//                .setScale(2, RoundingMode.HALF_UP);
//        BigDecimal dueLater = total.subtract(paidNow).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
//
//        sb.append("Summary\n");
//        if (weeklyTotal.signum() != 0) {
//            sb.append("  Weekly charges total:   ").append(m(weeklyTotal)).append("\n");
//        }
//        sb.append("  Security deposits:      ").append(m(nz(totalSecurityDeposit))).append("\n");
//        if (nz(totalDeliveryCharge).signum() != 0) {
//            sb.append("  Delivery charges:       ").append(m(nz(totalDeliveryCharge))).append("\n");
//        }
//        sb.append("  ---------------------\n")
//          .append("  Total (order):          ").append(m(total)).append("\n")
//          .append("  Paid now:               ").append(m(paidNow)).append("   \u2705\n");
//        if (dueLater.signum() > 0) {
//            sb.append("  Due at pickup:          ").append(m(dueLater)).append("\n");
//        }
//        sb.append("\n")
//          .append("Manage your order: ").append(userFrontendUrl).append("/my-orders\n")
//          .append("Need help? Reply to this email or contact ").append(supportEmail).append("\n\n")
//          .append("\u00A9 ").append(Year.now()).append(" WheelAssist Rental\n");
//
//        sendPlainEmail(recipientEmail, subject, sb.toString());
//    }
//
//    /**
//     * Driver assignment (plain text).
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
//          .append("Items to Deliver (Home Delivery)\n")
//          .append("-------------------------------------------------------------------------------------------\n")
//          .append(pad("Item", 28)).append("  ")
//          .append(pad("Qty", 3)).append("  ")
//          .append(pad("From \u2192 To", 23)).append("  ")
//          .append(pad("Slot", 14)).append("  ")
//          .append("Address\n")
//          .append("-------------------------------------------------------------------------------------------\n");
//
//        if (order.getRentalOrderItems() != null) {
//            for (RentalOrderItem rio : order.getRentalOrderItems()) {
//                if (rio.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) continue;
//
//                String itemName = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
//                String slot = safe(rio.getDeliveryTimeSlotLabel());
//                String addr = addressLine(rio);
//
//                sb.append(pad(truncate(itemName, 28), 28)).append("  ")
//                  .append(pad(String.valueOf(rio.getQuantity()), 3)).append("  ")
//                  .append(pad(dateRange(rio.getRentalDate(), rio.getReturnDate()), 23)).append("  ")
//                  .append(pad(truncate(slot, 14), 14)).append("  ")
//                  .append(safe(addr)).append("\n");
//            }
//        }
//
//        sb.append("-------------------------------------------------------------------------------------------\n\n")
//          .append("View assignments: ").append(adminFrontendUrl).append("/driver/assignments\n")
//          .append("This is an automated message. Please do not reply.\n\n")
//          .append("\u00A9 ").append(Year.now()).append(" WheelAssist Rental\n");
//
//        sendPlainEmail(driverEmail, subject, sb.toString());
//    }
//
//    /**
//     * Store pickup barcode to customer (accepts optional hosted PNG URL).
//     */
//    public void sendStorePickupBarcodeEmailToCustomer(User customer, RentalOrderItem item, String barcodeImageUrl) {
//        String subject = "Your pickup barcode – Order #" + item.getRentalOrder().getId();
//
//        String html =
//                "<p>Hello " + esc(customer != null ? customer.getFirstName() : "") + ",</p>" +
//                "<p>Your item is ready for pickup. Show this barcode at the store.</p>" +
//                "<p><strong>Order:</strong> #" + item.getRentalOrder().getId() + "<br/>" +
//                "<strong>Item:</strong> " + esc(item.getProduct() != null ? item.getProduct().getName() : "Item") + "<br/>" +
//                "<strong>Pickup code:</strong> " + esc(item.getPickupBarcode() != null ? item.getPickupBarcode() : "") + "</p>" +
//                (barcodeImageUrl != null && !barcodeImageUrl.isBlank()
//                        ? "<p><img src=\"" + barcodeImageUrl + "\" alt=\"Pickup Barcode\"/></p>"
//                        : "") +
//                "<p>Thanks,<br/>WheelAssist Rental</p>";
//        sendHtmlEmail(customer.getEmail(), subject, html);
//    }
//
//    /**
//     * Home-delivery: send return barcode when the item goes OUT_FOR_DELIVERY (accepts optional hosted PNG URL).
//     */
//    public void sendOutForDeliveryEmailWithReturnBarcode(User customer, RentalOrderItem item, String barcodeImageUrl) {
//        String subject = "Your delivery is on the way – Return barcode inside (Order #" + item.getRentalOrder().getId() + ")";
//
//        String html =
//                "<p>Hello " + esc(customer != null ? customer.getFirstName() : "") + ",</p>" +
//                "<p>Your item is out for delivery. Keep this barcode safe for returning the item.</p>" +
//                "<p><strong>Order:</strong> #" + item.getRentalOrder().getId() + "<br/>" +
//                "<strong>Item:</strong> " + esc(item.getProduct() != null ? item.getProduct().getName() : "Item") + "<br/>" +
//                "<strong>Return code:</strong> " + esc(item.getReturnBarcode() != null ? item.getReturnBarcode() : "") + "</p>" +
//                (barcodeImageUrl != null && !barcodeImageUrl.isBlank()
//                        ? "<p><img src=\"" + barcodeImageUrl + "\" alt=\"Return Barcode\"/></p>"
//                        : "") +
//                "<p>Thanks,<br/>WheelAssist Rental</p>";
//        sendHtmlEmail(customer.getEmail(), subject, html);
//    }
//
//    /**
//     * Due date reminder (3 days prior). Call from @Scheduled job.
//     */
//    public void sendDueDateReminderEmail(String to, RentalOrderItem item) {
//        String subject = "Reminder: Pickup scheduled in 3 days (Order #" + item.getRentalOrder().getId() + ")";
//        String body =
//                "Hello,\n\n" +
//                "This is a friendly reminder that your rental item is due for pickup/return in 3 days.\n\n" +
//                "Order: #" + item.getRentalOrder().getId() + "\n" +
//                "Item: " + (item.getProduct() != null ? item.getProduct().getName() : "Item") + "\n" +
//                "Return Date: " + dateSafe(item.getReturnDate()) + "\n\n" +
//                "Thank you,\nWheelAssist Rental";
//        sendPlainEmail(to, subject, body);
//    }
//
//    /* =================
//       Email send helpers
//       ================= */
//
//    private void sendPlainEmail(String toAddress, String subject, String textBody) {
//        try {
//            MimeMessage msg = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
//            helper.setFrom(supportEmail);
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
//    /* =========================
//       Formatting / safe helpers
//       ========================= */
//
//    private String generateFrontendLink(Set<Role> roles) {
//        if (roles != null && roles.contains(Role.ADMIN)) {
//            return adminFrontendUrl;
//        }
//        return userFrontendUrl;
//    }
//
//    private static String esc(String s) { return s == null ? "" : s; }
//    private static String safe(String s) { return s == null ? "" : s; }
//
//    private static String pad(String s, int width) {
//        if (s == null) s = "";
//        return String.format(Locale.ROOT, "%-" + width + "s", s);
//    }
//
//    private static String truncate(String s, int n) {
//        if (s == null) return "";
//        return (s.length() <= n) ? s : s.substring(0, n);
//    }
//
//    private static String m(BigDecimal v) {
//        if (v == null) return "-";
//        return "$" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
//    }
//
//    private static BigDecimal nz(BigDecimal v) {
//        return v == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
//                         : v.setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private static String dateRange(LocalDate from, LocalDate to) {
//        String a = (from == null) ? "?" : DATE_FMT.format(from);
//        String b = (to == null) ? "?"   : DATE_FMT.format(to);
//        return a + " \u2192 " + b;
//    }
//
//    private static String dateSafe(LocalDate d) {
//        return (d == null) ? "-" : DATE_FMT.format(d);
//    }
//
//    private static String addressLine(RentalOrderItem rio) {
//        if (rio == null || rio.getDeliveryAddress() == null) return null;
//        DeliveryAddress a = rio.getDeliveryAddress();
//        StringBuilder sb = new StringBuilder();
//        if (a.getStreet() != null && !a.getStreet().isBlank()) sb.append(a.getStreet());
//        String cityStateZip = "";
//        if (a.getCity() != null && !a.getCity().isBlank()) cityStateZip += a.getCity();
//        if (a.getState() != null && !a.getState().isBlank()) {
//            if (!cityStateZip.isEmpty()) cityStateZip += ", ";
//            cityStateZip += a.getState();
//        }
//        if (a.getZipCode() != null && !a.getZipCode().isBlank()) {
//            if (!cityStateZip.isEmpty()) cityStateZip += " ";
//            cityStateZip += a.getZipCode();
//        }
//        if (!cityStateZip.isEmpty()) {
//            if (sb.length() > 0) sb.append(", ");
//            sb.append(cityStateZip);
//        }
//        return sb.toString().trim();
//    }
//
//    private static void renderUserLineFromMap(StringBuilder sb, Map<String, Object> it) {
//        String name = str(it, "productName", "ProductName");
//        int qty     = intVal(it, "quantity", "Quantity");
//        LocalDate from = dateVal(it, "rentalDate", "productRentalDate");
//        LocalDate to   = dateVal(it, "returnDate", "productReturnDate");
//        String delOpt  = str(it, "deliveryOption", "productDeliveryOption");
//        String delShort = (delOpt == null)
//                ? "-"
//                : (delOpt.equalsIgnoreCase("HOME_DELIVERY") ? "Home"
//                   : (delOpt.equalsIgnoreCase("STORE_PICKUP") ? "Pickup" : delOpt));
//
//        BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productWeeklyCharge");
//        BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
//        BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
//        BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost", "productRentalFinalPrice");
//
//        sb.append(pad(truncate(name, 28), 28)).append("  ")
//          .append(pad(String.valueOf(qty), 3)).append("  ")
//          .append(pad(dateRange(from, to), 23)).append("  ")
//          .append(pad(delShort, 6)).append("  ")
//          .append(pad(m(weeklyPerUnit), 10)).append("  ")
//          .append(pad(m(depositPerUnit), 10)).append("  ")
//          .append(pad(m(deliveryPerUnit), 8)).append("  ")
//          .append(pad(m(lineFinalPrice), 12)).append("\n");
//
//        String timeSlot = str(it, "timeSlotLabel", "deliveryTimeSlotLabel", "productDeliveryTimeSlotLabel");
//        String addressLine = str(it, "deliveryAddressLine");
//        String storeLine   = str(it, "storeLocationLine");
//        if (timeSlot != null || addressLine != null || storeLine != null) {
//            sb.append("    ");
//            boolean printed = false;
//            if (timeSlot != null) {
//                sb.append("Slot: ").append(timeSlot);
//                printed = true;
//            }
//            if (addressLine != null) {
//                if (printed) sb.append(" | ");
//                sb.append("Addr: ").append(addressLine);
//                printed = true;
//            }
//            if (storeLine != null) {
//                if (printed) sb.append(" | ");
//                sb.append("Pickup: ").append(storeLine);
//            }
//            sb.append("\n");
//        }
//    }
//
//    private static void renderUserLineFromEntity(StringBuilder sb, RentalOrderItem rio) {
//        String name = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
//        int qty = rio.getQuantity() != null ? rio.getQuantity() : 0;
//        LocalDate from = rio.getRentalDate();
//        LocalDate to   = rio.getReturnDate();
//        String delShort = (rio.getDeliveryOption() == null)
//                ? "-"
//                : (rio.getDeliveryOption() == DeliveryOption.HOME_DELIVERY ? "Home" : "Pickup");
//
//        BigDecimal depositPerUnit = null;
//        if (rio.getSecurityDeposit() != null && qty > 0) {
//            depositPerUnit = rio.getSecurityDeposit()
//                    .divide(new BigDecimal(qty), 2, RoundingMode.HALF_UP);
//        }
//
//        BigDecimal lineFinalPrice = rio.getRentalPrice();
//
//        sb.append(pad(truncate(name, 28), 28)).append("  ")
//          .append(pad(String.valueOf(qty), 3)).append("  ")
//          .append(pad(dateRange(from, to), 23)).append("  ")
//          .append(pad(delShort, 6)).append("  ")
//          .append(pad("-", 10)).append("  ")
//          .append(pad(m(depositPerUnit), 10)).append("  ")
//          .append(pad("-", 8)).append("  ")
//          .append(pad(m(lineFinalPrice), 12)).append("\n");
//
//        String slot = safe(rio.getDeliveryTimeSlotLabel());
//        String addr = addressLine(rio);
//        if (!slot.isEmpty() || (addr != null && !addr.isEmpty())) {
//            sb.append("    ");
//            boolean printed = false;
//            if (!slot.isEmpty()) {
//                sb.append("Slot: ").append(slot);
//                printed = true;
//            }
//            if (addr != null && !addr.isEmpty()) {
//                if (printed) sb.append(" | ");
//                sb.append("Addr: ").append(addr);
//            }
//            sb.append("\n");
//        }
//    }
//
//    private static String str(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v != null) return String.valueOf(v);
//        }
//        return null;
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
//            if (v instanceof BigDecimal) {
//                return ((BigDecimal) v).setScale(2, RoundingMode.HALF_UP);
//            }
//            if (v instanceof Number) {
//                return BigDecimal.valueOf(((Number) v).doubleValue()).setScale(2, RoundingMode.HALF_UP);
//            }
//            try {
//                return new BigDecimal(String.valueOf(v)).setScale(2, RoundingMode.HALF_UP);
//            } catch (Exception ignore) {}
//        }
//        return null;
//    }
//
//    private static LocalDate dateVal(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v == null) continue;
//            if (v instanceof LocalDate) return (LocalDate) v;
//            try { return LocalDate.parse(String.valueOf(v)); } catch (Exception ignore) {}
//        }
//        return null;
//    }
//}




//package com.rental.service;
// 
//import java.time.format.DateTimeFormatter;
//import java.util.Set;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.stereotype.Service;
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
//    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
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
//    }

// package com.rental.service;
//
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//
//import jakarta.mail.MessagingException;
//import jakarta.mail.internet.MimeMessage;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.Year;
//import java.time.format.DateTimeFormatter;
//import java.util.List;
//import java.util.Locale;
//import java.util.Map;
//import java.util.Set;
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
//    @Value("${application.email}")
//    private String applicationEmail;
//
//    private static final DateTimeFormatter DATE_FMT =
//            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US);
//
//    /* ==========================
//       Public email entry points
//       ========================== */
//
//    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify?token=" + token;
//        String subject = "Email Verification - WheelAssist Rental";
//        String htmlContent =
//                "<p>Welcome to WheelAssist Rental!</p>" +
//                "<p>To complete your registration, please verify your email address by clicking the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify Email</a>" +
//                "<p style=\"margin-top:15px;\">If you did not create an account with us, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
//        String subject = "Password Reset Request - WheelAssist Rental";
//        String htmlContent =
//                "<p>We received a request to reset your password for your WheelAssist Rental account.</p>" +
//                "<p>To reset your password, please click the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#2196F3;color:white;text-decoration:none;border-radius:5px;\">Reset Password</a>" +
//                "<p style=\"margin-top:15px;\">This link is valid for a limited time. If you did not request a password reset, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
//        String fullMessage =
//                "<p><strong>You have received a new contact form submission from the WheelAssist Rental website.</strong></p>" +
//                "<p><strong>Name:</strong> " + esc(name) + "<br>" +
//                "<strong>Email:</strong> " + esc(email) + "<br>" +
//                "<strong>Subject:</strong> " + esc(subject) + "<br>" +
//                "<strong>Message:</strong><br>" + esc(messageBody) + "</p>" +
//                "<p>Please address this issue promptly.</p>";
//        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + esc(subject), fullMessage);
//    }
//
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
//        String subject = "Verify your new email address - WheelAssist Rental";
//        String htmlContent =
//                "<p>You've recently updated your email address for your WheelAssist Rental account. Please verify it by clicking the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify New Email</a>" +
//                "<p style=\"margin-top:15px;\">If you didn't request this change, please contact our support team immediately.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    /**
//     * Order confirmation email for customer.
//     * `items` lines are maps generated in service; we also have a fallback on entity values.
//     */
//    public void sendOrderConfirmationEmail(
//            String recipientEmail,
//            RentalOrder order,
//            List<Map<String, Object>> items,
//            BigDecimal totalDeliveryCharge,
//            BigDecimal totalSecurityDeposit,
//            DeliveryOption deliveryOptionHint,
//            StoreLocation storeLocationHint,
//            Driver firstAssignedDriver
//    ) {
//        String subject = "WheelAssist Rental – Order #" + order.getId() + " confirmed (paid)";
//
//        StringBuilder sb = new StringBuilder();
//        sb.append("WheelAssist Rental\n")
//          .append("Order Confirmation\n\n");
//
//        User u = order.getUser();
//        sb.append("Hello ").append(safe(u != null ? u.getFirstName() : null)).append(",\n\n")
//          .append("Thanks for your order! Your payment was successful and your rental is confirmed.\n")
//          .append("Order ID: ").append(order.getId()).append("\n")
//          .append("Placed on: ").append(DATE_FMT.format(LocalDate.now())).append("\n\n");
//
//        sb.append("Items\n")
//          .append("----------------------------------------------------------------------------------------------------\n")
//          .append(pad("Item", 28)).append("  ")
//          .append(pad("Qty", 3)).append("  ")
//          .append(pad("From \u2192 To", 23)).append("  ")
//          .append(pad("Type", 6)).append("  ")
//          .append(pad("Weekly/u", 10)).append("  ")
//          .append(pad("Deposit/u", 10)).append("  ")
//          .append(pad("Deliv/u", 8)).append("  ")
//          .append(pad("Line Total", 12)).append("\n")
//          .append("----------------------------------------------------------------------------------------------------\n");
//
//        BigDecimal weeklyTotal = BigDecimal.ZERO;
//        BigDecimal depositTotal = BigDecimal.ZERO;
//        BigDecimal deliveryTotal = BigDecimal.ZERO;
//        BigDecimal lineGrand = BigDecimal.ZERO;
//
//        boolean usedExternalItems = (items != null && !items.isEmpty());
//
//        if (usedExternalItems) {
//            for (Map<String, Object> it : items) {
//                renderUserLineFromMap(sb, it);
//
//                int qty = intVal(it, "quantity", "Quantity");
//                BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productWeeklyCharge");
//                BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
//                BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
//                BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost", "productRentalFinalPrice");
//
//                if (weeklyPerUnit != null) {
//                    weeklyTotal = weeklyTotal.add(weeklyPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//                if (depositPerUnit != null) {
//                    depositTotal = depositTotal.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//                if (deliveryPerUnit != null) {
//                    deliveryTotal = deliveryTotal.add(deliveryPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//                if (lineFinalPrice != null) {
//                    lineGrand = lineGrand.add(lineFinalPrice);
//                }
//            }
//        } else if (order.getRentalOrderItems() != null) {
//            for (RentalOrderItem rio : order.getRentalOrderItems()) {
//                renderUserLineFromEntity(sb, rio);
//
//                int qty = rio.getQuantity() != null ? rio.getQuantity() : 0;
//                if (rio.getSecurityDeposit() != null) {
//                    depositTotal = depositTotal.add(rio.getSecurityDeposit());
//                }
//                if (rio.getRentalPrice() != null) {
//                    lineGrand = lineGrand.add(rio.getRentalPrice());
//                }
//            }
//        }
//
//        sb.append("----------------------------------------------------------------------------------------------------\n");
//
//        BigDecimal paidNow = nz(order.getAmountPaidAtCheckout());
//        BigDecimal total   = (order.getTotalCost() != null ? order.getTotalCost() : lineGrand)
//                .setScale(2, RoundingMode.HALF_UP);
//        BigDecimal dueLater = total.subtract(paidNow).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
//
//        sb.append("Summary\n");
//        if (weeklyTotal.signum() != 0) {
//            sb.append("  Weekly charges total:   ").append(m(weeklyTotal)).append("\n");
//        }
//        sb.append("  Security deposits:      ").append(m(nz(totalSecurityDeposit))).append("\n");
//        if (nz(totalDeliveryCharge).signum() != 0) {
//            sb.append("  Delivery charges:       ").append(m(nz(totalDeliveryCharge))).append("\n");
//        }
//        sb.append("  ---------------------\n")
//          .append("  Total (order):          ").append(m(total)).append("\n")
//          .append("  Paid now:               ").append(m(paidNow)).append("   \u2705\n");
//        if (dueLater.signum() > 0) {
//            sb.append("  Due at pickup:          ").append(m(dueLater)).append("\n");
//        }
//        sb.append("\n")
//          .append("Manage your order: ").append(userFrontendUrl).append("/my-orders\n")
//          .append("Need help? Reply to this email or contact ").append(supportEmail).append("\n\n")
//          .append("\u00A9 ").append(Year.now()).append(" WheelAssist Rental\n");
//
//        sendPlainEmail(recipientEmail, subject, sb.toString());
//    }
//
//    /**
//     * Driver assignment (plain text).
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
//          .append("Items to Deliver (Home Delivery)\n")
//          .append("-------------------------------------------------------------------------------------------\n")
//          .append(pad("Item", 28)).append("  ")
//          .append(pad("Qty", 3)).append("  ")
//          .append(pad("From \u2192 To", 23)).append("  ")
//          .append(pad("Slot", 14)).append("  ")
//          .append("Address\n")
//          .append("-------------------------------------------------------------------------------------------\n");
//
//        if (order.getRentalOrderItems() != null) {
//            for (RentalOrderItem rio : order.getRentalOrderItems()) {
//                if (rio.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) continue;
//
//                String itemName = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
//                String slot = safe(rio.getDeliveryTimeSlotLabel());
//                String addr = addressLine(rio);
//
//                sb.append(pad(truncate(itemName, 28), 28)).append("  ")
//                  .append(pad(String.valueOf(rio.getQuantity()), 3)).append("  ")
//                  .append(pad(dateRange(rio.getRentalDate(), rio.getReturnDate()), 23)).append("  ")
//                  .append(pad(truncate(slot, 14), 14)).append("  ")
//                  .append(safe(addr)).append("\n");
//            }
//        }
//
//        sb.append("-------------------------------------------------------------------------------------------\n\n")
//          .append("View assignments: ").append(adminFrontendUrl).append("/driver/assignments\n")
//          .append("This is an automated message. Please do not reply.\n\n")
//          .append("\u00A9 ").append(Year.now()).append(" WheelAssist Rental\n");
//
//        sendPlainEmail(driverEmail, subject, sb.toString());
//    }
//
//    /**
//     * Store pickup barcode to customer (PNG/QR hosted URL or string).
//     */
//    public void sendStorePickupBarcodeEmailToCustomer(User customer, RentalOrderItem item, String barcodeImageUrl) {
//        String subject = "Your pickup barcode – Order #" + item.getRentalOrder().getId();
//
//        String html =
//                "<p>Hello " + esc(customer != null ? customer.getFirstName() : "") + ",</p>" +
//                "<p>Your item is ready for pickup. Show this barcode at the store.</p>" +
//                "<p><strong>Order:</strong> #" + item.getRentalOrder().getId() + "<br/>" +
//                "<strong>Item:</strong> " + esc(item.getProduct() != null ? item.getProduct().getName() : "Item") + "<br/>" +
//                "<strong>Pickup code:</strong> " + esc(item.getPickupBarcode() != null ? item.getPickupBarcode() : "") + "</p>" +
//                (barcodeImageUrl != null && !barcodeImageUrl.isBlank()
//                        ? "<p><img src=\"" + barcodeImageUrl + "\" alt=\"Pickup Barcode\"/></p>"
//                        : "") +
//                "<p>Thanks,<br/>WheelAssist Rental</p>";
//        sendHtmlEmail(customer.getEmail(), subject, html);
//    }
//
//    /**
//     * Home-delivery: send return barcode when the item goes OUT_FOR_DELIVERY.
//     */
//    public void sendOutForDeliveryEmailWithReturnBarcode(User customer, RentalOrderItem item, String barcodeImageUrl) {
//        String subject = "Your delivery is on the way – Return barcode inside (Order #" + item.getRentalOrder().getId() + ")";
//
//        String html =
//                "<p>Hello " + esc(customer != null ? customer.getFirstName() : "") + ",</p>" +
//                "<p>Your item is out for delivery. Keep this barcode safe for returning the item.</p>" +
//                "<p><strong>Order:</strong> #" + item.getRentalOrder().getId() + "<br/>" +
//                "<strong>Item:</strong> " + esc(item.getProduct() != null ? item.getProduct().getName() : "Item") + "<br/>" +
//                "<strong>Return code:</strong> " + esc(item.getReturnBarcode() != null ? item.getReturnBarcode() : "") + "</p>" +
//                (barcodeImageUrl != null && !barcodeImageUrl.isBlank()
//                        ? "<p><img src=\"" + barcodeImageUrl + "\" alt=\"Return Barcode\"/></p>"
//                        : "") +
//                "<p>Thanks,<br/>WheelAssist Rental</p>";
//        sendHtmlEmail(customer.getEmail(), subject, html);
//    }
//
//    /**
//     * Due date reminder (3 days prior). Call from @Scheduled job.
//     */
//    public void sendDueDateReminderEmail(String to, RentalOrderItem item) {
//        String subject = "Reminder: Pickup scheduled in 3 days (Order #" + item.getRentalOrder().getId() + ")";
//        String body =
//                "Hello,\n\n" +
//                "This is a friendly reminder that your rental item is due for pickup/return in 3 days.\n\n" +
//                "Order: #" + item.getRentalOrder().getId() + "\n" +
//                "Item: " + (item.getProduct() != null ? item.getProduct().getName() : "Item") + "\n" +
//                "Return Date: " + dateSafe(item.getReturnDate()) + "\n\n" +
//                "Thank you,\nWheelAssist Rental";
//        sendPlainEmail(to, subject, body);
//    }
//
//    /* =================
//       Email send helpers
//       ================= */
//
//    private void sendPlainEmail(String toAddress, String subject, String textBody) {
//        try {
//            MimeMessage msg = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
//            helper.setFrom(supportEmail);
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
//    /* =========================
//       Formatting / safe helpers
//       ========================= */
//
//    private String generateFrontendLink(Set<Role> roles) {
//        if (roles != null && roles.contains(Role.ADMIN)) {
//            return adminFrontendUrl;
//        }
//        return userFrontendUrl;
//    }
//
//    private static String esc(String s) { return s == null ? "" : s; }
//    private static String safe(String s) { return s == null ? "" : s; }
//
//    private static String pad(String s, int width) {
//        if (s == null) s = "";
//        return String.format(Locale.ROOT, "%-" + width + "s", s);
//    }
//
//    private static String truncate(String s, int n) {
//        if (s == null) return "";
//        return (s.length() <= n) ? s : s.substring(0, n);
//    }
//
//    private static String m(BigDecimal v) {
//        if (v == null) return "-";
//        return "$" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
//    }
//
//    private static BigDecimal nz(BigDecimal v) {
//        return v == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
//                         : v.setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private static String dateRange(LocalDate from, LocalDate to) {
//        String a = (from == null) ? "?" : DATE_FMT.format(from);
//        String b = (to == null) ? "?"   : DATE_FMT.format(to);
//        return a + " \u2192 " + b;
//    }
//
//    private static String dateSafe(LocalDate d) {
//        return (d == null) ? "-" : DATE_FMT.format(d);
//    }
//
//    private static String addressLine(RentalOrderItem rio) {
//        if (rio == null || rio.getDeliveryAddress() == null) return null;
//        DeliveryAddress a = rio.getDeliveryAddress();
//        StringBuilder sb = new StringBuilder();
//        if (a.getStreet() != null && !a.getStreet().isBlank()) sb.append(a.getStreet());
//        String cityStateZip = "";
//        if (a.getCity() != null && !a.getCity().isBlank()) cityStateZip += a.getCity();
//        if (a.getState() != null && !a.getState().isBlank()) {
//            if (!cityStateZip.isEmpty()) cityStateZip += ", ";
//            cityStateZip += a.getState();
//        }
//        if (a.getZipCode() != null && !a.getZipCode().isBlank()) {
//            if (!cityStateZip.isEmpty()) cityStateZip += " ";
//            cityStateZip += a.getZipCode();
//        }
//        if (!cityStateZip.isEmpty()) {
//            if (sb.length() > 0) sb.append(", ");
//            sb.append(cityStateZip);
//        }
//        return sb.toString().trim();
//    }
//
//    private static void renderUserLineFromMap(StringBuilder sb, Map<String, Object> it) {
//        String name = str(it, "productName", "ProductName");
//        int qty     = intVal(it, "quantity", "Quantity");
//        LocalDate from = dateVal(it, "rentalDate", "productRentalDate");
//        LocalDate to   = dateVal(it, "returnDate", "productReturnDate");
//        String delOpt  = str(it, "deliveryOption", "productDeliveryOption");
//        String delShort = (delOpt == null)
//                ? "-"
//                : (delOpt.equalsIgnoreCase("HOME_DELIVERY") ? "Home"
//                   : (delOpt.equalsIgnoreCase("STORE_PICKUP") ? "Pickup" : delOpt));
//
//        BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productWeeklyCharge");
//        BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
//        BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
//        BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost", "productRentalFinalPrice");
//
//        sb.append(pad(truncate(name, 28), 28)).append("  ")
//          .append(pad(String.valueOf(qty), 3)).append("  ")
//          .append(pad(dateRange(from, to), 23)).append("  ")
//          .append(pad(delShort, 6)).append("  ")
//          .append(pad(m(weeklyPerUnit), 10)).append("  ")
//          .append(pad(m(depositPerUnit), 10)).append("  ")
//          .append(pad(m(deliveryPerUnit), 8)).append("  ")
//          .append(pad(m(lineFinalPrice), 12)).append("\n");
//
//        String timeSlot = str(it, "timeSlotLabel", "deliveryTimeSlotLabel", "productDeliveryTimeSlotLabel");
//        String addressLine = str(it, "deliveryAddressLine");
//        String storeLine   = str(it, "storeLocationLine");
//        if (timeSlot != null || addressLine != null || storeLine != null) {
//            sb.append("    ");
//            boolean printed = false;
//            if (timeSlot != null) {
//                sb.append("Slot: ").append(timeSlot);
//                printed = true;
//            }
//            if (addressLine != null) {
//                if (printed) sb.append(" | ");
//                sb.append("Addr: ").append(addressLine);
//                printed = true;
//            }
//            if (storeLine != null) {
//                if (printed) sb.append(" | ");
//                sb.append("Pickup: ").append(storeLine);
//            }
//            sb.append("\n");
//        }
//    }
//
//    private static void renderUserLineFromEntity(StringBuilder sb, RentalOrderItem rio) {
//        String name = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
//        int qty = rio.getQuantity() != null ? rio.getQuantity() : 0;
//        LocalDate from = rio.getRentalDate();
//        LocalDate to   = rio.getReturnDate();
//        String delShort = (rio.getDeliveryOption() == null)
//                ? "-"
//                : (rio.getDeliveryOption() == DeliveryOption.HOME_DELIVERY ? "Home" : "Pickup");
//
//        BigDecimal depositPerUnit = null;
//        if (rio.getSecurityDeposit() != null && qty > 0) {
//            depositPerUnit = rio.getSecurityDeposit()
//                    .divide(new BigDecimal(qty), 2, RoundingMode.HALF_UP);
//        }
//
//        BigDecimal lineFinalPrice = rio.getRentalPrice();
//
//        sb.append(pad(truncate(name, 28), 28)).append("  ")
//          .append(pad(String.valueOf(qty), 3)).append("  ")
//          .append(pad(dateRange(from, to), 23)).append("  ")
//          .append(pad(delShort, 6)).append("  ")
//          .append(pad("-", 10)).append("  ")
//          .append(pad(m(depositPerUnit), 10)).append("  ")
//          .append(pad("-", 8)).append("  ")
//          .append(pad(m(lineFinalPrice), 12)).append("\n");
//
//        String slot = safe(rio.getDeliveryTimeSlotLabel());
//        String addr = addressLine(rio);
//        if (!slot.isEmpty() || (addr != null && !addr.isEmpty())) {
//            sb.append("    ");
//            boolean printed = false;
//            if (!slot.isEmpty()) {
//                sb.append("Slot: ").append(slot);
//                printed = true;
//            }
//            if (addr != null && !addr.isEmpty()) {
//                if (printed) sb.append(" | ");
//                sb.append("Addr: ").append(addr);
//            }
//            sb.append("\n");
//        }
//    }
//
//    private static String str(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v != null) return String.valueOf(v);
//        }
//        return null;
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
//            if (v instanceof BigDecimal) {
//                return ((BigDecimal) v).setScale(2, RoundingMode.HALF_UP);
//            }
//            if (v instanceof Number) {
//                return BigDecimal.valueOf(((Number) v).doubleValue()).setScale(2, RoundingMode.HALF_UP);
//            }
//            try {
//                return new BigDecimal(String.valueOf(v)).setScale(2, RoundingMode.HALF_UP);
//            } catch (Exception ignore) {}
//        }
//        return null;
//    }
//
//    private static LocalDate dateVal(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v == null) continue;
//            if (v instanceof LocalDate) return (LocalDate) v;
//            try { return LocalDate.parse(String.valueOf(v)); } catch (Exception ignore) {}
//        }
//        return null;
//    }
//}

 

//package com.rental.service;
//
//import com.rental.entity.Driver;
//import com.rental.entity.RentalOrder;
//import com.rental.entity.RentalOrderItem;
//import com.rental.entity.Role;
//import com.rental.entity.StoreLocation;
//import com.rental.entity.User;
//import com.rental.enums.DeliveryOption;
//
//import jakarta.mail.MessagingException;
//import jakarta.mail.internet.MimeMessage;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.mail.javamail.MimeMessageHelper;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.Year;
//import java.time.format.DateTimeFormatter;
//import java.util.Locale;
//import java.util.List;
//import java.util.Map;
//import java.util.Set;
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
//    @Value("${application.email}")
//    private String applicationEmail;
//
//    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US);
//
//
//    public void sendVerificationEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify?token=" + token;
//        String subject = "Email Verification - WheelAssist Rental";
//        String htmlContent = "<p>Welcome to WheelAssist Rental!</p>" +
//                "<p>To complete your registration, please verify your email address by clicking the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify Email</a>" +
//                "<p style=\"margin-top:15px;\">If you did not create an account with us, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendResetPasswordEmail(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/reset-password?token=" + token;
//        String subject = "Password Reset Request - WheelAssist Rental";
//        String htmlContent = "<p>We received a request to reset your password for your WheelAssist Rental account.</p>" +
//                "<p>To reset your password, please click the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#2196F3;color:white;text-decoration:none;border-radius:5px;\">Reset Password</a>" +
//                "<p style=\"margin-top:15px;\">This link is valid for a limited time. If you did not request a password reset, please ignore this email.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    public void sendContactFormSubmissionToSupport(String name, String email, String subject, String messageBody) {
//        String fullMessage = "<p><strong>You have received a new contact form submission from the WheelAssist Rental website.</strong></p>" +
//                "<p><strong>Name:</strong> " + esc(name) + "<br>" +
//                "<strong>Email:</strong> " + esc(email) + "<br>" +
//                "<strong>Subject:</strong> " + esc(subject) + "<br>" +
//                "<strong>Message:</strong><br>" + esc(messageBody) + "</p>" +
//                "<p>Please address this issue promptly.</p>";
//        sendHtmlEmail(supportEmail, "New Contact Form Submission: " + esc(subject), fullMessage);
//    }
//
//    public void sendEmailChangeVerification(String to, String token, Set<Role> roles) {
//        String link = generateFrontendLink(roles) + "/verify-updated-email?token=" + token;
//        String subject = "Verify your new email address - WheelAssist Rental";
//        String htmlContent = "<p>You've recently updated your email address for your WheelAssist Rental account. Please verify it by clicking the button below:</p>" +
//                "<a href=\"" + link + "\" style=\"display:inline-block;padding:10px 20px;background-color:#4CAF50;color:white;text-decoration:none;border-radius:5px;\">Verify New Email</a>" +
//                "<p style=\"margin-top:15px;\">If you didn't request this change, please contact our support team immediately.</p>" +
//                "<p>Thank you,<br>The WheelAssist Rental Team</p>";
//        sendHtmlEmail(to, subject, htmlContent);
//    }
//
//    private String generateFrontendLink(Set<Role> roles) {
//        if (roles != null && roles.contains(Role.ADMIN)) {
//            return adminFrontendUrl;
//        }
//        return userFrontendUrl;
//    }
//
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
//        String subject = "WheelAssist Rental – Order #" + order.getId() + " confirmed (paid)";
//
//        StringBuilder sb = new StringBuilder();
//        sb.append("WheelAssist Rental\n");
//        sb.append("Order Confirmation\n\n");
//
//        User u = order.getUser();
//        sb.append("Hello ").append(safe(u != null ? u.getFirstName() : null)).append(",\n\n");
//        sb.append("Thanks for your order! Your payment was successful and your rental is confirmed.\n");
//        sb.append("Order ID: ").append(order.getId()).append("\n");
//        sb.append("Placed on: ").append(DATE_FMT.format(LocalDate.now())).append("\n\n");
//
//        sb.append("Items\n");
//        sb.append("----------------------------------------------------------------------------------------------------\n");
//        sb.append(pad("Item", 28)).append("  ")
//          .append(pad("Qty", 3)).append("  ")
//          .append(pad("From → To", 23)).append("  ")
//          .append(pad("Type", 6)).append("  ")
//          .append(pad("Weekly/u", 10)).append("  ")
//          .append(pad("Deposit/u", 10)).append("  ")
//          .append(pad("Deliv/u", 8)).append("  ")
//          .append(pad("Line Total", 12)).append("\n");
//        sb.append("----------------------------------------------------------------------------------------------------\n");
//
//        BigDecimal weeklyTotal = BigDecimal.ZERO;
//        BigDecimal depositTotal = BigDecimal.ZERO;
//        BigDecimal deliveryTotal = BigDecimal.ZERO;
//        BigDecimal lineGrand = BigDecimal.ZERO;
//
//        boolean usedExternalItems = (items != null && !items.isEmpty());
//
//        if (usedExternalItems) {
//            for (Map<String, Object> it : items) {
//                renderUserLineFromMap(sb, it);
//
//                int qty = intVal(it, "quantity", "Quantity");
//                BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productTotalWeeklyCostPerItem");
//                BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
//                BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
//                BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost");
//
//                if (weeklyPerUnit != null)  weeklyTotal  = weeklyTotal.add(weeklyPerUnit.multiply(BigDecimal.valueOf(qty)));
//                if (depositPerUnit != null) depositTotal = depositTotal.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                if (deliveryPerUnit != null)deliveryTotal= deliveryTotal.add(deliveryPerUnit.multiply(BigDecimal.valueOf(qty)));
//                if (lineFinalPrice != null) lineGrand    = lineGrand.add(lineFinalPrice);
//            }
//        } else {
//            // Fallback: derive from RentalOrderItem entities
//            if (order.getRentalOrderItems() != null) {
//                for (RentalOrderItem rio : order.getRentalOrderItems()) {
//                    renderUserLineFromEntity(sb, rio);
//
//                    int qty = rio.getQuantity();
//                    // We don't have explicit weeklyPerUnit in DB; skip weeklyTotal aggregation here.
//                    if (rio.getSecurityDeposit() != null)
//                        depositTotal = depositTotal.add(rio.getSecurityDeposit());
//                    // deliveryPerUnit is not persisted; skip aggregation.
//                    if (rio.getRentalPrice() != null)
//                        lineGrand = lineGrand.add(rio.getRentalPrice());
//                }
//            }
//        }
//
//        sb.append("----------------------------------------------------------------------------------------------------\n");
//
//        BigDecimal paidNow = nz(order.getAmountPaidAtCheckout());
//        BigDecimal total   = (order.getTotalCost() != null ? order.getTotalCost() : lineGrand).setScale(2, RoundingMode.HALF_UP);
//        BigDecimal dueLater = total.subtract(paidNow).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
//
//        // Summary
//        sb.append("Summary\n");
//        if (weeklyTotal.signum() != 0) sb.append("  Weekly charges total:   ").append(m(weeklyTotal)).append("\n");
//        sb.append("  Security deposits:      ").append(m(nz(totalSecurityDeposit))).append("\n");
//        if (nz(totalDeliveryCharge).signum() != 0) {
//            sb.append("  Delivery charges:       ").append(m(nz(totalDeliveryCharge))).append("\n");
//        }
//        sb.append("  ---------------------\n");
//        sb.append("  Total (order):          ").append(m(total)).append("\n");
//        sb.append("  Paid now:               ").append(m(paidNow)).append("   ✅\n");
//        if (dueLater.signum() > 0) {
//            sb.append("  Due at pickup:          ").append(m(dueLater)).append("\n");
//        }
//        sb.append("\n");
//
//        sb.append("Manage your order: ").append(userFrontendUrl).append("/my-orders\n");
//        sb.append("Need help? Reply to this email or contact ").append(supportEmail).append("\n\n");
//        sb.append("© ").append(Year.now()).append(" WheelAssist Rental\n");
//
//        sendPlainEmail(recipientEmail, subject, sb.toString());
//    }
//
//    /**
//     * Plain-text driver assignment email. Shows only HOME_DELIVERY items assigned
//     * to the given driver (if provided); otherwise shows all HOME_DELIVERY items.
//     */
//    public void sendDriverAssignmentEmail(String driverEmail, RentalOrder order, User customer) {
//        String subject = "New Delivery Assignment – Order #" + order.getId();
//
//        StringBuilder sb = new StringBuilder();
//        sb.append("WheelAssist Rental\n");
//        sb.append("New Delivery Assignment\n\n");
//
//        sb.append("Order ID: ").append(order.getId()).append("\n");
//        sb.append("Customer: ").append(safe(customer != null ? customer.getFirstName() : null))
//          .append(" ").append(safe(customer != null ? customer.getLastName() : null)).append("\n");
//        sb.append("Contact:  ").append(safe(customer != null ? customer.getEmail() : null)).append("\n\n");
//
//        sb.append("Items to Deliver (Home Delivery)\n");
//        sb.append("-------------------------------------------------------------------------------------------\n");
//        sb.append(pad("Item", 28)).append("  ")
//          .append(pad("Qty", 3)).append("  ")
//          .append(pad("From → To", 23)).append("  ")
//          .append(pad("Slot", 14)).append("  ")
//          .append("Address\n");
//        sb.append("-------------------------------------------------------------------------------------------\n");
//
//        if (order.getRentalOrderItems() != null) {
//            for (RentalOrderItem rio : order.getRentalOrderItems()) {
//                if (rio.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) continue;
//
//                String itemName = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
//                String slot = safe(rio.getDeliveryTimeSlotLabel());
//                String addr = addressLine(rio);
//
//                sb.append(pad(truncate(itemName, 28), 28)).append("  ")
//                  .append(pad(String.valueOf(rio.getQuantity()), 3)).append("  ")
//                  .append(pad(dateRange(rio.getRentalDate(), rio.getReturnDate()), 23)).append("  ")
//                  .append(pad(truncate(slot, 14), 14)).append("  ")
//                  .append(safe(addr)).append("\n");
//            }
//        }
//
//        sb.append("-------------------------------------------------------------------------------------------\n\n");
//        sb.append("View assignments: ").append(adminFrontendUrl).append("/driver/assignments\n");
//        sb.append("This is an automated message. Please do not reply.\n\n");
//        sb.append("© ").append(Year.now()).append(" WheelAssist Rental\n");
//
//        sendPlainEmail(driverEmail, subject, sb.toString());
//    }
//
//    /* =================
//       Email send helpers
//       ================= */
//
//    private void sendPlainEmail(String toAddress, String subject, String textBody) {
//        try {
//            MimeMessage msg = mailSender.createMimeMessage();
//            MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
//            helper.setFrom(supportEmail);
//            helper.setTo(toAddress);
//            helper.setSubject(subject);
//            helper.setText(textBody, false); // plain text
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
//
//    private void renderUserLineFromMap(StringBuilder sb, Map<String, Object> it) {
//        String name = str(it, "productName", "ProductName");
//        int qty     = intVal(it, "quantity", "Quantity");
//        LocalDate from = dateVal(it, "rentalDate", "productRentalDate");
//        LocalDate to   = dateVal(it, "returnDate", "productReturnDate");
//        String delOpt  = str(it, "deliveryOption", "productDeliveryOption");
//        String delShort = delOpt == null ? "-" :
//                (delOpt.equalsIgnoreCase("HOME_DELIVERY") ? "Home" :
//                 delOpt.equalsIgnoreCase("STORE_PICKUP")  ? "Pickup" : delOpt);
//
//        BigDecimal weeklyPerUnit  = money(it, "weeklyPerUnit", "productWeeklyCharge");
//        BigDecimal depositPerUnit = money(it, "depositPerUnit", "productSecurityDeposit");
//        BigDecimal deliveryPerUnit= money(it, "deliveryPerUnit", "productDeliveryCharge");
//        BigDecimal lineFinalPrice = money(it, "lineFinalPrice", "productTotalCost", "productRentalFinalPrice");
//
//        sb.append(pad(truncate(name, 28), 28)).append("  ")
//          .append(pad(String.valueOf(qty), 3)).append("  ")
//          .append(pad(dateRange(from, to), 23)).append("  ")
//          .append(pad(delShort, 6)).append("  ")
//          .append(pad(m(weeklyPerUnit), 10)).append("  ")
//          .append(pad(m(depositPerUnit), 10)).append("  ")
//          .append(pad(m(deliveryPerUnit), 8)).append("  ")
//          .append(pad(m(lineFinalPrice), 12)).append("\n");
//
//        String timeSlot = str(it, "timeSlotLabel", "deliveryTimeSlotLabel", "productDeliveryTimeSlotLabel");
//        String addressLine = str(it, "deliveryAddressLine");
//        String storeLine   = str(it, "storeLocationLine");
//        if (timeSlot != null || addressLine != null || storeLine != null) {
//            sb.append("    ");
//            boolean printed = false;
//            if (timeSlot != null) { sb.append("Slot: ").append(timeSlot); printed = true; }
//            if (addressLine != null) { if (printed) sb.append(" | "); sb.append("Addr: ").append(addressLine); printed = true; }
//            if (storeLine != null) { if (printed) sb.append(" | "); sb.append("Pickup: ").append(storeLine); }
//            sb.append("\n");
//        }
//    }
//
//    private void renderUserLineFromEntity(StringBuilder sb, RentalOrderItem rio) {
//        String name = rio.getProduct() != null ? rio.getProduct().getName() : "Item";
//        int qty = rio.getQuantity();
//        LocalDate from = rio.getRentalDate();
//        LocalDate to   = rio.getReturnDate();
//        String delShort = rio.getDeliveryOption() == null ? "-" :
//                (rio.getDeliveryOption() == DeliveryOption.HOME_DELIVERY ? "Home" : "Pickup");
//
//        BigDecimal depositPerUnit = null;
//        if (rio.getSecurityDeposit() != null && qty > 0) {
//            depositPerUnit = rio.getSecurityDeposit().divide(new BigDecimal(qty), 2, RoundingMode.HALF_UP);
//        }
//
//        BigDecimal lineFinalPrice = rio.getRentalPrice();
//
//        sb.append(pad(truncate(name, 28), 28)).append("  ")
//          .append(pad(String.valueOf(qty), 3)).append("  ")
//          .append(pad(dateRange(from, to), 23)).append("  ")
//          .append(pad(delShort, 6)).append("  ")
//          .append(pad("-", 10)).append("  ")
//          .append(pad(m(depositPerUnit), 10)).append("  ")
//          .append(pad("-", 8)).append("  ")
//          .append(pad(m(lineFinalPrice), 12)).append("\n");
//
//        String slot = safe(rio.getDeliveryTimeSlotLabel());
//        String addr = addressLine(rio);
//        if (!slot.isEmpty() || (addr != null && !addr.isEmpty())) {
//            sb.append("    ");
//            boolean printed = false;
//            if (!slot.isEmpty()) { sb.append("Slot: ").append(slot); printed = true; }
//            if (addr != null && !addr.isEmpty()) { if (printed) sb.append(" | "); sb.append("Addr: ").append(addr); }
//            sb.append("\n");
//        }
//    }
//
//    private static String esc(String s) { return s == null ? "" : s; }
//    private static String safe(String s) { return s == null ? "" : s; }
//
//    private static String pad(String s, int width) {
//        if (s == null) s = "";
//        return String.format(Locale.ROOT, "%-" + width + "s", s);
//    }
//
//    private static String truncate(String s, int n) {
//        if (s == null) return "";
//        if (s.length() <= n) return s;
//        return s.substring(0, n);
//    }
//
//    private static String m(BigDecimal v) {
//        if (v == null) return "-";
//        return "$" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
//    }
//
//    private static BigDecimal nz(BigDecimal v) {
//        return v == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
//                : v.setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private static String dateRange(LocalDate from, LocalDate to) {
//        String a = (from == null) ? "?" : DATE_FMT.format(from);
//        String b = (to == null) ? "?"   : DATE_FMT.format(to);
//        return a + " → " + b;
//    }
//
//    private static String addressLine(RentalOrderItem rio) {
//        if (rio == null || rio.getDeliveryAddress() == null) return null;
//        var a = rio.getDeliveryAddress();
//        StringBuilder sb = new StringBuilder();
//        if (a.getStreet() != null) sb.append(a.getStreet());
//        if (a.getCity() != null || a.getState() != null || a.getZipCode() != null) {
//            if (sb.length() > 0) sb.append(", ");
//            if (a.getCity() != null) sb.append(a.getCity()).append(", ");
//            if (a.getState() != null) sb.append(a.getState()).append(" ");
//            if (a.getZipCode() != null) sb.append(a.getZipCode());
//        }
//        return sb.toString().trim();
//    }
//
//    private static String str(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v == null) continue;
//            return String.valueOf(v);
//        }
//        return null;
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
//            try { return new BigDecimal(String.valueOf(v)).setScale(2, RoundingMode.HALF_UP); } catch (Exception ignore) {}
//        }
//        return null;
//    }
//
//    private static LocalDate dateVal(Map<String, Object> m, String... keys) {
//        for (String k : keys) {
//            Object v = m.get(k);
//            if (v == null) continue;
//            if (v instanceof LocalDate) return (LocalDate) v;
//            try { return LocalDate.parse(String.valueOf(v)); } catch (Exception ignore) {}
//        }
//        return null;
//    }
//    
// 
//}
