package com.rental.service;

import java.math.BigDecimal;

import com.rental.dto.PaymentConfirmationRequest;

/**
 * Interface for a payment gateway service.
 * This can be implemented by different providers like Stripe, PayPal, etc.
 */
public interface PaymentGatewayService {
    /**
     * Processes a payment through the gateway.
     *
     * @param orderId The ID of the rental order.
     * @param amount The amount to be charged.
     * @param transactionId The transaction ID from the client-side.
     * @param paymentToken A token representing the card details.
     * @return true if the payment is successful, false otherwise.
     */
    boolean processPayment(Long orderId, BigDecimal amount, String transactionId, String paymentToken);
}