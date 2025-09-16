package com.rental.globalexception;

public class RentalOrderItemNotFoundException extends RuntimeException {
	private static final long serialVersionUID = 1L;
	public RentalOrderItemNotFoundException(String m){
		super(m);
		}
	}

