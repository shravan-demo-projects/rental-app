package com.rental.globalexception;

public class GeoDataFetchException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public GeoDataFetchException(String message) {
        super(message);
    }
}