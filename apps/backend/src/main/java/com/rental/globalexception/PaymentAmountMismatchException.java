package com.rental.globalexception;

public class PaymentAmountMismatchException extends RuntimeException { 
	
	private static final long serialVersionUID = 1L;
	
	public PaymentAmountMismatchException(String m){
		super(m);
		}
	}