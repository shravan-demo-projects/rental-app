package com.rental.globalexception;

public class AboutUsNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
 public AboutUsNotFoundException(String message) {
     super(message);
 }
}