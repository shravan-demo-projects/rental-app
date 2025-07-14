package com.rental.globalexception;


public class UnauthorizedAddressAccessException extends RuntimeException {
	

	private static final long serialVersionUID = 1L;

    public UnauthorizedAddressAccessException(String message) {
        super(message);
    }

    public UnauthorizedAddressAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}