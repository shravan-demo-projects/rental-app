package com.rental.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import com.rental.enums.PaymentMethod;
import com.rental.enums.RentalStatus;
import java.time.LocalDate;


@Entity
@Table(name = "rental_orders")
public class RentalOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
	

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @Column(name = "user_full_name")
    private String userFullName;
    
    @Column(name = "total_cost", precision = 10, scale = 2)
    private BigDecimal totalCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "rental_status", nullable = false)
    private RentalStatus rentalStatus;

    @Column(name = "stripe_session_id")
    private String stripeSessionId;

    @Column(name = "stripe_payment_intent_id")
    private String stripePaymentIntentId;
    
    @Column(name = "stripe_payment_method_id")
    private String stripePaymentMethodId;
    
    @Column(name = "stripe_customer_id")
    private String stripeCustomerId; 
    
    @Column(name = "card_onfile_consent")
    private Boolean cardOnFileConsent = false;

    @OneToMany(mappedBy = "rentalOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<RentalOrderItem> rentalOrderItems = new ArrayList<>();
    
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 20)
    private PaymentMethod paymentMethod;

    @Column(name = "amount_paid_at_checkout", precision = 10, scale = 2)
    private BigDecimal amountPaidAtCheckout;
    
    
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = Instant.now();
    }

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	
	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getUserFullName() {
		return userFullName;
	}

	public void setUserFullName(String userFullName) {
		this.userFullName = userFullName;
	}

	public BigDecimal getTotalCost() {
		return totalCost;
	}

	public void setTotalCost(BigDecimal totalCost) {
		this.totalCost = totalCost;
	}

	public RentalStatus getRentalStatus() {
		return rentalStatus;
	}

	public void setRentalStatus(RentalStatus rentalStatus) {
		this.rentalStatus = rentalStatus;
	}

	public String getStripeSessionId() {
		return stripeSessionId;
	}

	public void setStripeSessionId(String stripeSessionId) {
		this.stripeSessionId = stripeSessionId;
	}

	public String getStripePaymentIntentId() {
		return stripePaymentIntentId;
	}

	public void setStripePaymentIntentId(String stripePaymentIntentId) {
		this.stripePaymentIntentId = stripePaymentIntentId;
	}

	public String getStripePaymentMethodId() {
		return stripePaymentMethodId;
	}

	public void setStripePaymentMethodId(String stripePaymentMethodId) {
		this.stripePaymentMethodId = stripePaymentMethodId;
	}

	public String getStripeCustomerId() {
		return stripeCustomerId;
	}

	public void setStripeCustomerId(String stripeCustomerId) {
		this.stripeCustomerId = stripeCustomerId;
	}

	public Boolean getCardOnFileConsent() {
		return cardOnFileConsent;
	}

	public void setCardOnFileConsent(Boolean cardOnFileConsent) {
		this.cardOnFileConsent = cardOnFileConsent;
	}

	public List<RentalOrderItem> getRentalOrderItems() {
		return rentalOrderItems;
	}

	public void setRentalOrderItems(List<RentalOrderItem> rentalOrderItems) {
		this.rentalOrderItems = rentalOrderItems;
	}

	public PaymentMethod getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(PaymentMethod paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public BigDecimal getAmountPaidAtCheckout() {
		return amountPaidAtCheckout;
	}

	public void setAmountPaidAtCheckout(BigDecimal amountPaidAtCheckout) {
		this.amountPaidAtCheckout = amountPaidAtCheckout;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}
}