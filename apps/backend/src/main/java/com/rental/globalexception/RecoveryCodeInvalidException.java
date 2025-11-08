package com.rental.globalexception;

public class RecoveryCodeInvalidException extends RuntimeException {

	private static final long serialVersionUID = 1L;
	
    public RecoveryCodeInvalidException(String msg) { super(msg); }
}
