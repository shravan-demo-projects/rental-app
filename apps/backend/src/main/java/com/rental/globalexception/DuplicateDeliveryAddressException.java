package com.rental.globalexception;


public class DuplicateDeliveryAddressException extends RuntimeException {
	

	private static final long serialVersionUID = 1L;

    public DuplicateDeliveryAddressException(String message) {
        super(message);
    }

    public DuplicateDeliveryAddressException(String message, Throwable cause) {
        super(message, cause);
    }
}