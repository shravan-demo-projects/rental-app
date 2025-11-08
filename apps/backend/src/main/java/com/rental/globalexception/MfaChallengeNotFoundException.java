package com.rental.globalexception;

public class MfaChallengeNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public MfaChallengeNotFoundException(String msg) {
        super(msg);
    }
}
