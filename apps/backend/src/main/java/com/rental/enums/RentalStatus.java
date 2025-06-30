//package com.rental.enums;
//
//public enum DeliveryStatus {
//	PENDING, CONFIRMED, SHIPPED, DELIVERED, RETURNED, CANCELLED, OVERDUE
//}


package com.rental.enums;

public enum RentalStatus {
    DRAFT,                 // Order initiated, but payment is pending
    PENDING_PAYMENT,       // Awaiting payment confirmation
    PENDING_CONFIRMATION,  // Payment received, awaiting admin/driver confirmation
    CONFIRMED,             // Order is confirmed and ready for delivery/pickup
    IN_RENTAL,             // Item is with the customer
    SHIPPED,               // (For Home Delivery) Item is on its way
    DELIVERED,             // (For Home Delivery) Item has been delivered
    RETURNED,              // Item has been successfully returned
    CANCELLED,             // Order was cancelled
    OVERDUE,               // Return date has passed
    PAYMENT_FAILED,        // Payment attempt failed
    PENDING_DISPATCH       // For Home Delivery, payment confirmed but no driver available yet
}