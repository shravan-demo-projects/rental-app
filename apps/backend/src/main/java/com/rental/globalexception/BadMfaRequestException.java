package com.rental.globalexception;

/**
 * Thrown if client calls /verify-mfa without providing either code or recoveryCode,
 * or sends an invalid payload logic-wise.
 */
public class BadMfaRequestException extends RuntimeException {
	
	
	private static final long serialVersionUID = 1L;
	
    public BadMfaRequestException(String msg) { super(msg); }
}
