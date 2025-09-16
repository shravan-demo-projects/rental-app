package com.rental.globalexception;

public class InvalidSlotLabelException extends RuntimeException { 
	
	private static final long serialVersionUID = 1L;
	
	public InvalidSlotLabelException(String m){
		super(m);
		}
	}