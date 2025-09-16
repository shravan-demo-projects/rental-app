package com.rental.globalexception;

public class OutOfDeliveryRangeException extends RuntimeException {
	private static final long serialVersionUID = 1L;
	public OutOfDeliveryRangeException(String m){
		super(m);
		}
	}

