package com.rental.globalexception;

public class DuplicateDeliveryRateException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public DuplicateDeliveryRateException(String message) {
        super(message);
    }
}
