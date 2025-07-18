package com.rental.globalexception;

public class SpecificationNotFoundException extends RuntimeException{
	
	private static final long serialVersionUID = 1L;


    public SpecificationNotFoundException(String message) {
        super(message);
    }

}
