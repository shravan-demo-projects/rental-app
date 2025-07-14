package com.rental.globalexception;

public class InvalidDeliveryRateException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public InvalidDeliveryRateException(String message) {
        super(message);
    }
}