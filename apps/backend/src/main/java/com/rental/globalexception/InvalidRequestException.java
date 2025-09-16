package com.rental.globalexception;

public class InvalidRequestException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public InvalidRequestException(String m){
		super(m);
		}
	}