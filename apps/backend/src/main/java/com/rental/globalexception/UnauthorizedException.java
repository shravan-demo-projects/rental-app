package com.rental.globalexception;

public class UnauthorizedException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public UnauthorizedException(String m){
		
		super(m);
		
		}
	}