package com.rental.globalexception;

public class RentalOrderNotFoundException extends RuntimeException {
	public RentalOrderNotFoundException(String m){
		super(m);
		}
	}