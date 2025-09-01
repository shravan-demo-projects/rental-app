package com.rental.enums;

public enum RentalStatus {
	
    PENDING_PAYMENT("Pending Payment"),
    PAYMENT_FAILED("Payment Failed"),
    PAYMENT_SUCCESSFUL("Payment Successful - Awaiting Processing"),
    PENDING_DISPATCH("Pending Driver Assignment/Internal Preparation"),
    CONFIRMED("Confirmed - Ready for Dispatch/Pickup"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    READY_FOR_PICKUP("Ready for Customer Pickup"),
    DELIVERED("Delivered to Customer"),
    PICKED_UP("Picked Up by Customer"),

    IN_RENTAL("Currently Rented"),

    RETURNED("Returned Successfully"),
    OVERDUE("Overdue - Item not returned on time"),

    CANCELLED("Cancelled"),
	
	EXTENDED("Extended"),
	PENDING_STORE_PICKUP("Deposit Paid, Waiting at Store"),
	
	CANCELLED_AUTO("Auto Close"), 
	
	CLOSED("Closed");
	
	

    private final String displayName;

    RentalStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}