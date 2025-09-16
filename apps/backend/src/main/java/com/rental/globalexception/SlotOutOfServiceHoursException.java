package com.rental.globalexception;

public class SlotOutOfServiceHoursException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
	public SlotOutOfServiceHoursException(String m){
		super(m);
		}
	}