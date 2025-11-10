package com.rental.globalexception;

public class ReferralConfigNotFoundException extends RuntimeException {
    public ReferralConfigNotFoundException(String message) {
        super(message);
    }
}
