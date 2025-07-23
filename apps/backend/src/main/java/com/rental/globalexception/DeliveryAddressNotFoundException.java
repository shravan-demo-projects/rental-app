package com.rental.globalexception;


public class DeliveryAddressNotFoundException extends RuntimeException {

	

	private static final long serialVersionUID = 1L;
	
    public DeliveryAddressNotFoundException(String message) {
        super(message);
    }
//
//    public DeliveryAddressNotFoundException(String message, Throwable cause) {
//        super(message, cause);
//    }
}