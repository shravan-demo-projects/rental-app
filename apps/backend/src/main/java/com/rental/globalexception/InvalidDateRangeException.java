package com.rental.globalexception;

public class InvalidDateRangeException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public InvalidDateRangeException(String m){
		super(m);
		}
	}