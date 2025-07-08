package com.rental.dto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class ResponseBuilder {

    public static ResponseEntity<SuccessResponse> build(HttpStatus status, String message, Object data) {
        SuccessResponse response = new SuccessResponse(
                status.value(),
                message,
                data
        );
        return new ResponseEntity<>(response, status);
    }
}
