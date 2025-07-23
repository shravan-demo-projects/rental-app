package com.rental.globalexception;

public class ContactUsNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
 public ContactUsNotFoundException(String message) {
     super(message);
 }
}
