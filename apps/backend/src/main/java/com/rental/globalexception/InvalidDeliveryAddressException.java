package com.rental.globalexception;

public class InvalidDeliveryAddressException extends RuntimeException {
	

	private static final long serialVersionUID = 1L;

    public InvalidDeliveryAddressException(String message) {
        super(message);
    }

    public InvalidDeliveryAddressException(String message, Throwable cause) {
        super(message, cause);
    }
}