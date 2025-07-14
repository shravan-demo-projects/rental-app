package com.rental.globalexception;

public class DuplicateStoreException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public DuplicateStoreException(String message) {
        super(message);
    }
}