package com.rental.controller;

import com.rental.dto.*;
import com.rental.service.RentalService;
import com.stripe.Stripe;
import com.stripe.model.PaymentIntent;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.param.checkout.SessionCreateParams.PaymentIntentData.SetupFutureUsage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    @Value("${stripe.secret.key}")
    private String stripeSecretKey;

    @Value("${stripe.success.url}")
    private String successUrl;

    @Value("${stripe.cancel.url}")
    private String cancelUrl;

    @Value("${allowed.origins}")
    private String allowedOriginsProperty;

    @Autowired
    private RentalService rentalService;

    @PostMapping("/create-checkout-session")
    public ResponseEntity<SuccessResponse> createCheckoutSession(
            @Valid @RequestBody CreateCheckoutSessionRequest request,
            HttpServletRequest httpRequest) {

        Stripe.apiKey = stripeSecretKey;

        try {
            String origin = httpRequest.getHeader("Origin");
            List<String> allowedOrigins = Arrays.stream(allowedOriginsProperty.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();

            if (origin == null || !allowedOrigins.contains(origin.trim())) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid or missing Origin header", null);
            }


            String dynamicSuccessUrl = resolveRedirectUrl(origin, successUrl);
            String dynamicCancelUrl  = resolveRedirectUrl(origin, cancelUrl);

            BigDecimal amount = request.getAmount();
            long amountInCents = amount
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();

            SessionCreateParams.LineItem.PriceData.ProductData productData =
                    SessionCreateParams.LineItem.PriceData.ProductData.builder()
                            .setName("Rental Booking")
                            .build();

            SessionCreateParams.LineItem.PriceData priceData =
                    SessionCreateParams.LineItem.PriceData.builder()
                            .setCurrency("usd")
                            .setUnitAmount(amountInCents)
                            .setProductData(productData)
                            .build();

            SessionCreateParams.LineItem lineItem =
                    SessionCreateParams.LineItem.builder()
                            .setPriceData(priceData)
                            .setQuantity(1L)
                            .build();

            boolean consent = Boolean.TRUE.equals(request.getCardOnFileConsent());
            String existingCustomerId = request.getStripeCustomerId(); 
            SessionCreateParams.Builder builder = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setSuccessUrl(dynamicSuccessUrl)
                    .setCancelUrl(request.getCancelUrl() != null ? request.getCancelUrl() : dynamicCancelUrl)
                    .addLineItem(lineItem)
                    .putMetadata("userId", String.valueOf(request.getUserId()))
                    .putMetadata("cardOnFileConsent", String.valueOf(consent));

            if (consent) {
                if (existingCustomerId != null && !existingCustomerId.isBlank()) {
                    builder.setCustomer(existingCustomerId);
                } else {
                    builder.setCustomerCreation(SessionCreateParams.CustomerCreation.ALWAYS);
                }
                builder.setPaymentIntentData(
                        SessionCreateParams.PaymentIntentData.builder()
                                .setSetupFutureUsage(SetupFutureUsage.OFF_SESSION)
                                .build()
                );
            }
            Session session = Session.create(builder.build());

            Map<String, Object> body = new HashMap<>();
            body.put("sessionId", session.getId());
            return ResponseBuilder.build(HttpStatus.CREATED, "Stripe session created", body);

        } catch (Exception e) {
            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Stripe error", e.getMessage());
        }
    }

    @GetMapping("/session-details")
    public ResponseEntity<SuccessResponse> getSessionDetails(@RequestParam String sessionId) {
        Stripe.apiKey = stripeSecretKey;

        try {
            Session session = Session.retrieve(sessionId);
            String paymentIntentId = session.getPaymentIntent();

            PaymentIntent pi = paymentIntentId != null ? PaymentIntent.retrieve(paymentIntentId) : null;

            Long amountTotalInCents = session.getAmountTotal();
            BigDecimal amountInDollars = amountTotalInCents == null
                    ? BigDecimal.ZERO
                    : BigDecimal.valueOf(amountTotalInCents).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            Map<String, Object> response = new HashMap<>();
            response.put("paymentIntentId", paymentIntentId);
            response.put("paymentMethodId", pi != null ? pi.getPaymentMethod() : null);
            response.put("amountTotal", amountInDollars);
            response.put("userId", session.getMetadata() != null ? session.getMetadata().get("userId") : null);
            response.put("cardOnFileConsent",
                    session.getMetadata() != null && Boolean.parseBoolean(session.getMetadata().getOrDefault("cardOnFileConsent", "false")));
            response.put("stripeCustomerId", session.getCustomer());

            return ResponseBuilder.build(HttpStatus.OK, "Session details fetched", response);

        } catch (Exception e) {
            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to retrieve session details", e.getMessage());
        }
    }
    
    @PostMapping("/record-payment")
    public ResponseEntity<SuccessResponse> recordPayment(@Valid @RequestBody RecordPaymentRequest request) {
        try {
            Stripe.apiKey = stripeSecretKey;

            Session session = Session.retrieve(request.getPaymentToken());
            
            String checkoutStatus = session.getStatus();    
            String paymentStatus  = session.getPaymentStatus();

            if (!"complete".equalsIgnoreCase(checkoutStatus)) {
                return ResponseBuilder.build(
                    HttpStatus.PAYMENT_REQUIRED,
                    "Checkout session is not complete yet.",
                    Map.of(
                        "status", checkoutStatus,
                        "paymentStatus", paymentStatus,
                        "sessionId", session.getId()
                    )
                );
            }
            if (!"paid".equalsIgnoreCase(paymentStatus)) {
                return ResponseBuilder.build(
                    HttpStatus.PAYMENT_REQUIRED,
                    "Checkout session is not paid yet.",
                    Map.of(
                        "status", checkoutStatus,
                        "paymentStatus", paymentStatus,
                        "sessionId", session.getId()
                    )
                );
            }

            String paymentIntentId = session.getPaymentIntent();
            PaymentIntent intent = paymentIntentId != null ? PaymentIntent.retrieve(paymentIntentId) : null;

            BigDecimal amountFromSession = Optional.ofNullable(session.getAmountTotal())
                    .map(c -> BigDecimal.valueOf(c).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP))
                    .orElse(BigDecimal.ZERO);

            boolean consent = request.getCardOnFileConsent() != null
                    ? request.getCardOnFileConsent()
                    : (session.getMetadata() != null && Boolean.parseBoolean(session.getMetadata().getOrDefault("cardOnFileConsent", "false")));

            String stripeCustomerId = session.getCustomer();
            String paymentMethodId  = consent && intent != null ? intent.getPaymentMethod() : null;

            Map<String, Object> result = rentalService.createAndConfirmRentalOrderAfterPayment(
                    request.getUserId(),
                    amountFromSession,
                    session.getId(),
                    paymentIntentId,
                    paymentMethodId,
                    stripeCustomerId,
                    consent,
                    request.getItems(),
                    request.getCouponCode(),
                    request.getDiscountAmount()
            );

            return ResponseBuilder.build(
                    HttpStatus.OK,
                    "Payment recorded and rental order created",
                    Map.of("orderId", result.get("orderId"))
            );

        } catch (Exception e) {
            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "Error recording payment", e.getMessage());
        }
    }

    private String resolveRedirectUrl(String origin, String relativePath) {
        if (relativePath.startsWith("http")) return relativePath;
        return origin + relativePath;
    }
}