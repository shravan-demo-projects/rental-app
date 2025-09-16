package com.rental.globalexception;

public class InvalidWeeklyRateException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;

    public InvalidWeeklyRateException(String msg) {
    	super(msg);
    	}
}
