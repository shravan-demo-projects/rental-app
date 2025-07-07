package com.rental.dto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class ResponseBuilder {

    public static ResponseEntity<SuccessResponse> build(HttpStatus status, String message, Object data, HttpServletRequest request) {
        SuccessResponse response = new SuccessResponse(
                status.value(),
                message,
                data,
                request.getRequestURI()
        );
        return new ResponseEntity<>(response, status);
    }
}
