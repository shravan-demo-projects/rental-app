package com.rental.globalexception;

public class InvalidBusinessHoursException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public InvalidBusinessHoursException(String message) {
        super(message);
    }
}