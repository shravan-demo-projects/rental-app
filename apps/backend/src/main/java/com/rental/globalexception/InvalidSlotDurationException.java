package com.rental.globalexception;

public class InvalidSlotDurationException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public InvalidSlotDurationException(String m){
		super(m);
		}
	}