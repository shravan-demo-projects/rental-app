package com.rental.globalexception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidDeliverySlotConfigException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public InvalidDeliverySlotConfigException(String message) {
        super(message);
    }
}