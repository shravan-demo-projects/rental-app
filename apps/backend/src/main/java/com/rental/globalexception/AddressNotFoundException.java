package com.rental.globalexception;

public class AddressNotFoundException extends RuntimeException { 
	
	private static final long serialVersionUID = 1L;
	
	public AddressNotFoundException(String m){
		super(m);
		}
	}