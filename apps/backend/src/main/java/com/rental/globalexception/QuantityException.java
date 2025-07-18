package com.rental.globalexception;

public class QuantityException extends RuntimeException{


	private static final long serialVersionUID = 1L;
	
    public QuantityException(String message) {
        super(message);
    }
	
	
}
