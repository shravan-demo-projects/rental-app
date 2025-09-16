package com.rental.globalexception;

public class CartEmptyException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public CartEmptyException(String m){
		super(m);
		}
	}