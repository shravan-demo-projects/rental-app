package com.rental.globalexception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class CostConfigurationException extends RuntimeException {
	

	private static final long serialVersionUID = 1L;
	

    public CostConfigurationException(String message) {
        super(message);
    }
//
//    public CostConfigurationException(String message, Throwable cause) {
//        super(message, cause);
//    }
}