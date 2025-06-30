package com.rental.serviceimpl;

import com.rental.service.PaymentGatewayService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A service that simulates integration with the Stripe Payment Gateway for US-based transactions.
 * In a real application, you would use the Stripe Java SDK (com.stripe:stripe-java) and
 * make actual API calls to Stripe's servers.
 *
 * This simulation assumes you've already obtained a secure token from the client-side (e.g., using Stripe Elements).
 */
@Service
public class StripePaymentGatewayService implements PaymentGatewayService {

    /**
     * Simulates processing a credit card payment using mock logic.
     * @param orderId The rental order ID.
     * @param amount The amount to charge in USD.
     * @param transactionId A mock transaction ID.
     * @param paymentToken A mock payment token (e.g., from Stripe Elements).
     * @return true if the payment is successful, false otherwise.
     */
    @Override
    public boolean processPayment(Long orderId, BigDecimal amount, String transactionId, String paymentToken) {
        System.out.println("--- Simulating Stripe Payment Gateway Transaction ---");
        System.out.println("Processing payment for Order ID: " + orderId);
        System.out.println("Amount: $" + amount + " USD");
        System.out.println("Transaction ID: " + transactionId);
        System.out.println("Payment Token (simulated): " + paymentToken);

        // --- Real-world Stripe API call would go here ---
        // Example using Stripe Java SDK:
        // Stripe.apiKey = "sk_test_YOUR_SECRET_KEY"; // Set your secret key
        // try {
        //     Map<String, Object> params = new HashMap<>();
        //     params.put("amount", amount.multiply(BigDecimal.valueOf(100)).longValue()); // Amount in cents
        //     params.put("currency", "usd");
        //     params.put("source", paymentToken); // Use the token from the client
        //     params.put("description", "Rental Order " + orderId);
        //
        //     Charge charge = Charge.create(params);
        //     // Check charge.getStatus()
        //     return "succeeded".equals(charge.getStatus());
        // } catch (StripeException e) {
        //     System.err.println("Stripe payment failed: " + e.getMessage());
        //     return false;
        // }
        // ----------------------------------------------------

        // --- Simplified simulation logic ---
        // For demonstration, simulate a random success/failure and check for common test card prefixes
        // (e.g., from Stripe's testing documentation).
        boolean isSuccess = ThreadLocalRandom.current().nextDouble() > 0.1; // 90% success rate

        // You can use a mock token prefix to simulate different card types
        if (paymentToken.startsWith("tok_visa_")) {
            System.out.println("Simulating a Visa card payment...");
        } else if (paymentToken.startsWith("tok_mastercard_")) {
            System.out.println("Simulating a Mastercard payment...");
        }

        if (isSuccess) {
            System.out.println("Payment successful. Transaction ID: " + transactionId);
            return true;
        } else {
            System.err.println("Payment failed. Simulating a payment decline by Stripe.");
            return false;
        }
    }
}