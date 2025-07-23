package com.rental.globalexception;

public class ContactUsAlreadyExistsException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
 public ContactUsAlreadyExistsException(String message) {
     super(message);
 }
}
