package com.rental.globalexception;

public class DeliveryRateNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public DeliveryRateNotFoundException(String message) {
        super(message);
    }
}