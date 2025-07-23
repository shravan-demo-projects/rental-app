package com.rental.globalexception;

public class ContactFormFieldNotFoundException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
 public ContactFormFieldNotFoundException(String message) {
     super(message);
 }
}