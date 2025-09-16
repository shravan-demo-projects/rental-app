package com.rental.globalexception;

public class WeeklyRateConfigNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;

    public WeeklyRateConfigNotFoundException(String msg) {
    	super(msg);
    	}
}
