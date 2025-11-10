package com.rental.globalexception;

public class CouponsNotFoundException extends RuntimeException {
    public CouponsNotFoundException(String message) {
        super(message);
    }
}
