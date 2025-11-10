//package com.rental.dto;
//
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//
//public class ResponseBuilder {
//
//    public static ResponseEntity<SuccessResponse> build(HttpStatus status, String message, Object data) {
//        SuccessResponse response = new SuccessResponse(
//                status.value(),
//                message,
//                data
//        );
//        return new ResponseEntity<>(response, status);
//    }
//}



package com.rental.dto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(ResponseBuilder.class);

    /** Core builder you already had */
    public static ResponseEntity<SuccessResponse> build(HttpStatus status, String message, Object data) {
        SuccessResponse response = new SuccessResponse(status.value(), message, data);
        return new ResponseEntity<>(response, status);
    }

    /** Convenience: 200 OK */
    public static ResponseEntity<SuccessResponse> ok(String message, Object data) {
        return build(HttpStatus.OK, message, data);
    }

    /** Convenience: 201 Created */
    public static ResponseEntity<SuccessResponse> created(String message, Object data) {
        return build(HttpStatus.CREATED, message, data);
    }

    /** Convenience: 400 Bad Request (ErrorResponse) */
    public static ResponseEntity<ErrorResponse> badRequest(String message) {
        return error(HttpStatus.BAD_REQUEST, message);
    }

    /** Convenience: 401 Unauthorized (ErrorResponse) */
    public static ResponseEntity<ErrorResponse> unauthorized(String message) {
        return error(HttpStatus.UNAUTHORIZED, message);
    }

    /** Convenience: 403 Forbidden (ErrorResponse) */
    public static ResponseEntity<ErrorResponse> forbidden(String message) {
        return error(HttpStatus.FORBIDDEN, message);
    }

    /** Convenience: 404 Not Found (ErrorResponse) */
    public static ResponseEntity<ErrorResponse> notFound(String message) {
        return error(HttpStatus.NOT_FOUND, message);
    }

    /** Convenience: 500 Internal Server Error (ErrorResponse) */
    public static ResponseEntity<ErrorResponse> serverError(String message) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, message);
    }

    /** Generic error builder */
    public static ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        if (status.is5xxServerError()) {
            log.error("API error {}: {}", status.value(), message);
        } else {
            log.warn("API error {}: {}", status.value(), message);
        }
        ErrorResponse err = new ErrorResponse(status.value(), status.getReasonPhrase(), message);
        return new ResponseEntity<>(err, status);
    }
}
