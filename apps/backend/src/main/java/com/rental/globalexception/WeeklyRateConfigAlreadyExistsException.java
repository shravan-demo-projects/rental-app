package com.rental.globalexception;

public class WeeklyRateConfigAlreadyExistsException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;

    public WeeklyRateConfigAlreadyExistsException(String msg) {
    	super(msg);
    	}
}
