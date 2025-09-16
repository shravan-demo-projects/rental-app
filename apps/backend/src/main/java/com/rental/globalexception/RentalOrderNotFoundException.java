package com.rental.globalexception;

public class RentalOrderNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public RentalOrderNotFoundException(String m){
		super(m);
		}
	}