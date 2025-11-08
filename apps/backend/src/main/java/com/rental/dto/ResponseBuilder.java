package com.rental.dto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class ResponseBuilder {
    private boolean success;
    private String message;
    private Object data;

    public ResponseBuilder(boolean success, String message, Object data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    // Optional: getters and setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public static ResponseEntity<SuccessResponse> build(HttpStatus status, String message, Object data) {
        SuccessResponse response = new SuccessResponse(
                status.value(),
                message,
                data
        );
        return new ResponseEntity<>(response, status);
    }
}