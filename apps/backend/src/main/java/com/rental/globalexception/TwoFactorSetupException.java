package com.rental.globalexception;

/**
 * Thrown if QR generation fails or something unexpected in 2FA init.
 */
public class TwoFactorSetupException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public TwoFactorSetupException(String msg, Throwable cause) { super(msg, cause); }
}
