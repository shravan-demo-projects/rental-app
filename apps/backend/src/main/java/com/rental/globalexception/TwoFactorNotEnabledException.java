package com.rental.globalexception;

public class TwoFactorNotEnabledException extends RuntimeException {
	
	
	private static final long serialVersionUID = 1L;
	
	
    public TwoFactorNotEnabledException(String msg) { super(msg); }
}
