package com.rental.controller;

import com.stripe.Stripe;
import com.stripe.model.PaymentIntent;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.rental.service.RentalService;
import com.rental.enums.DeliveryOption;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    @Value("${stripe.secret.key}")
    private String stripeSecretKey;

    @Value("${stripe.success.url}")
    private String successUrl;

    @Value("${stripe.cancel.url}")
    private String cancelUrl;

    @Autowired
    private RentalService rentalService;

    @PostMapping("/create-checkout-session")
    public Map<String, String> createCheckoutSession(@RequestBody Map<String, Object> data) {
        Stripe.apiKey = stripeSecretKey;

        long amount = ((Number) data.get("amount")).longValue();
        String cancelUrlFromFrontend = data.containsKey("cancelUrl") ?
            data.get("cancelUrl").toString() : cancelUrl;
        		 
        
        String userId = data.containsKey("userId") ? data.get("userId").toString() : null;

        if (userId == null) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "User ID is required to create a checkout session.");
            return errorResponse;
        }

        try {
           
            SessionCreateParams.LineItem.PriceData.ProductData productData =
                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                    .setName("Rental Booking")
                    .build();

            SessionCreateParams.LineItem.PriceData priceData =
                SessionCreateParams.LineItem.PriceData.builder()
                    .setCurrency("usd")
                    .setUnitAmount(amount)
                    .setProductData(productData)
                    .build();

            SessionCreateParams.LineItem lineItem =
                SessionCreateParams.LineItem.builder()
                    .setPriceData(priceData)
                    .setQuantity(1L)
                    .build();

            SessionCreateParams.Builder paramsBuilder = SessionCreateParams.builder()
                .addLineItem(lineItem)
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrlFromFrontend);
            
            Map<String, String> metadata = new HashMap<>();
            metadata.put("userId", userId);
            paramsBuilder.putAllMetadata(metadata);

            Session session = Session.create(paramsBuilder.build());

            Map<String, String> response = new HashMap<>();
            response.put("sessionId", session.getId());
            return response;

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return errorResponse;
        }
    }

    @GetMapping("/session-details")
    public Map<String, Object> getSessionDetails(@RequestParam String sessionId) {
        Stripe.apiKey = stripeSecretKey;
        try {
            Session session = Session.retrieve(sessionId);
            
            String paymentIntentId = null;
            if (session.getPaymentIntent() != null) {
                 PaymentIntent intent = PaymentIntent.retrieve(session.getPaymentIntent());
                 paymentIntentId = intent.getId();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("paymentIntentId", paymentIntentId);
            response.put("amountTotal", session.getAmountTotal());
            response.put("userId", session.getMetadata() != null ? session.getMetadata().get("userId") : null);

            return response;
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return errorResponse;
        }
    }

    @PostMapping("/record-payment")
    public Map<String, String> recordPayment(@RequestBody Map<String, Object> payload) {
        System.out.println("Recording payment: " + payload);
        
        String userIdStr = (String) payload.get("userId");
        Long userId = (userIdStr != null && !userIdStr.isEmpty()) ? Long.parseLong(userIdStr) : null;
        BigDecimal amount = BigDecimal.valueOf(((Number) payload.get("amount")).doubleValue() / 100);
        String paymentToken = (String) payload.get("paymentToken"); // This is the Stripe sessionId
        String transactionId = (String) payload.get("transactionId"); // This is the Stripe PaymentIntentId

        // Extract rental details from payload
        LocalDate rentalDate = LocalDate.parse((String) payload.get("rentalDate"));
        LocalDate returnDate = LocalDate.parse((String) payload.get("returnDate"));
        DeliveryOption deliveryOption = DeliveryOption.valueOf((String) payload.get("deliveryOption"));
        Long deliveryAddressId = (payload.get("deliveryAddressId") != null) ?
                                ((Number) payload.get("deliveryAddressId")).longValue() : null;


        if (userId == null) {
            return Map.of("error", "User ID is required to record payment and create order.");
        }

        try {
            Map<String, Object> result = rentalService.createAndConfirmRentalOrderAfterPayment(
                userId, amount, paymentToken, transactionId,
                rentalDate, returnDate, deliveryOption, deliveryAddressId
            );

            return Map.of(
                "status", "payment recorded and order created successfully",
                "orderId", result.get("orderId").toString()
            );
        } catch (Exception e) {
            e.printStackTrace();
            return Map.of("error", "Error recording payment and creating order: " + e.getMessage());
        }
    }
    
}