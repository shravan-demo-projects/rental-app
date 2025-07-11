//package com.rental.enums;
//
//public enum RentalStatus {
//    DRAFT,                 
//    PENDING_PAYMENT,       
//    PENDING_CONFIRMATION,  
//    CONFIRMED,           
//    IN_RENTAL,             
//    SHIPPED,              
//    DELIVERED,            
//    RETURNED,              
//    CANCELLED,            
//    OVERDUE,             
//    PAYMENT_FAILED,        
//    PENDING_DISPATCH,    
//    PAYMENT_SUCCESSFUL
//}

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

    CANCELLED("Cancelled");

    private final String displayName;

    RentalStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}