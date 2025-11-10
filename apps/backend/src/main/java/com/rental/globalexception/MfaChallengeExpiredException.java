package com.rental.globalexception;

public class MfaChallengeExpiredException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public MfaChallengeExpiredException(String msg) {
        super(msg);
    }
}
