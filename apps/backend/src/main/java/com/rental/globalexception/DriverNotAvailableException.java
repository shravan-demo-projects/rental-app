package com.rental.globalexception;

public class DriverNotAvailableException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;


    public DriverNotAvailableException(String message) {
        super(message);
    }

    public DriverNotAvailableException(String message, Throwable cause) {
        super(message, cause);
    }
}