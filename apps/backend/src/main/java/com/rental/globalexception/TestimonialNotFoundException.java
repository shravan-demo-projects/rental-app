package com.rental.globalexception;

public class TestimonialNotFoundException extends RuntimeException {
    public TestimonialNotFoundException(String message) {
        super(message);
    }
}