package com.rental.globalexception;


public class MergeAddressException extends RuntimeException {
	

	private static final long serialVersionUID = 1L;

    public MergeAddressException(String message) {
        super(message);
    }

    public MergeAddressException(String message, Throwable cause) {
        super(message, cause);
    }
}