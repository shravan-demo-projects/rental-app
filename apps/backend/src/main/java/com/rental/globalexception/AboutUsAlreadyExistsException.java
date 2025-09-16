package com.rental.globalexception;

public class AboutUsAlreadyExistsException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public AboutUsAlreadyExistsException(String message) {
     super(message);
    }
}
