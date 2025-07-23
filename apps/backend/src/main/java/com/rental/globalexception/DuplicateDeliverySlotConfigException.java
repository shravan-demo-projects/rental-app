package com.rental.globalexception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateDeliverySlotConfigException extends RuntimeException {
	
	private static final long serialVersionUID = 1L;
	
    public DuplicateDeliverySlotConfigException(String message) {
        super(message);
    }
}