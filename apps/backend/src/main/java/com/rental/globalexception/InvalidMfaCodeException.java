package com.rental.globalexception;

public class InvalidMfaCodeException extends RuntimeException {
	

	private static final long serialVersionUID = 1L;

	
    public InvalidMfaCodeException(String msg) {
        super(msg);
    }
}
