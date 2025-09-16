package com.rental.globalexception;

public class DeliveryChargeNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public DeliveryChargeNotFoundException(String m){
		super(m);
		}
	}