package com.rental.dto;

import java.time.LocalDateTime;

public class SuccessResponse {
    private LocalDateTime timestamp;
    private int status;
    private String message;
    private Object data;
    private String path;

    public SuccessResponse(int status, String message, Object data, String path) {
        this.timestamp = LocalDateTime.now();
        this.status = status;
        this.message = message;
        this.data = data;
        this.path = path;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Object getData() {
        return data;
    }

    public String getPath() {
        return path;
    }
}
