package com.rental.globalexception;

public class SkuAlreadyExistException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public SkuAlreadyExistException(String message) { super(message); }
}
