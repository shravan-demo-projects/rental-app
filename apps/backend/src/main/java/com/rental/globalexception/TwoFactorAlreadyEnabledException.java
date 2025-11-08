package com.rental.globalexception;

public class TwoFactorAlreadyEnabledException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public TwoFactorAlreadyEnabledException(String msg) { super(msg); }
}
