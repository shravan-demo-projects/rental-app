package com.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class PaymentConfirmationRequest {

    @NotBlank(message = "Transaction ID is required.")
    private String transactionId;

    @NotNull(message = "Amount paid is required.")
    private BigDecimal amountPaid;

    @NotBlank(message = "Payment token is required.")
    private String paymentToken;

	public PaymentConfirmationRequest(@NotBlank(message = "Transaction ID is required.") String transactionId,
			@NotNull(message = "Amount paid is required.") BigDecimal amountPaid,
			@NotBlank(message = "Payment token is required.") String paymentToken) {
		super();
		this.transactionId = transactionId;
		this.amountPaid = amountPaid;
		this.paymentToken = paymentToken;
	}

	public String getTransactionId() {
		return transactionId;
	}

	public void setTransactionId(String transactionId) {
		this.transactionId = transactionId;
	}

	public BigDecimal getAmountPaid() {
		return amountPaid;
	}

	public void setAmountPaid(BigDecimal amountPaid) {
		this.amountPaid = amountPaid;
	}

	public String getPaymentToken() {
		return paymentToken;
	}

	public void setPaymentToken(String paymentToken) {
		this.paymentToken = paymentToken;
	}

	
    
}