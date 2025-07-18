//package com.rental.globalexception;

//
//import jakarta.validation.ConstraintViolation;
//
//import jakarta.validation.ConstraintViolationException;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.dao.DataAccessException;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.http.converter.HttpMessageNotReadableException;
//import org.springframework.security.access.AccessDeniedException;
//import org.springframework.security.authentication.BadCredentialsException;
//import org.springframework.validation.BindException;
//import org.springframework.validation.FieldError;
//import org.springframework.web.HttpMediaTypeNotSupportedException;
//import org.springframework.web.HttpRequestMethodNotSupportedException;
//import org.springframework.web.bind.MethodArgumentNotValidException;
//import org.springframework.web.bind.MissingServletRequestParameterException;
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import org.springframework.web.bind.annotation.RestControllerAdvice;
//import org.springframework.web.multipart.MaxUploadSizeExceededException;
//import org.springframework.web.servlet.NoHandlerFoundException;
//
//import com.rental.dto.ErrorResponse;
//
//import java.util.HashMap;
//import java.util.Map;
//import java.util.stream.Collectors;
//
//@RestControllerAdvice
//public class GlobalExceptionHandler {
//
//    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
//    
//    
//
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ResponseEntity<Map<String, String>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
//        logger.error("Validation failed: {}", ex.getMessage());
//        Map<String, String> errors = new HashMap<>();
//        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
//            errors.put(error.getField(), error.getDefaultMessage());
//        }
//        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
//    }
//
//    @ExceptionHandler(ConstraintViolationException.class)
//    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
//        logger.error("Constraint violation: {}", ex.getMessage());
//        String message = ex.getConstraintViolations().stream()
//                .map(ConstraintViolation::getMessage)
//                .collect(Collectors.joining(", "));
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
//    }
//
//    @ExceptionHandler(MissingServletRequestParameterException.class)
//    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
//        logger.error("Missing parameter: {}", ex.getParameterName());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Missing parameter: " + ex.getParameterName());
//    }
//
//    @ExceptionHandler(HttpMessageNotReadableException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidBody(HttpMessageNotReadableException ex) {
//        logger.error("Invalid JSON: {}", ex.getMessage());
//        String rootCauseMessage = ex.getMostSpecificCause() != null
//                ? ex.getMostSpecificCause().getMessage()
//                : "Invalid request body";
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, rootCauseMessage);
//    }
//
//    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
//    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
//        logger.error("Method not allowed: {}", ex.getMethod());
//        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed: " + ex.getMethod());
//    }
//
//    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
//    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
//        logger.error("Unsupported media type: {}", ex.getContentType());
//        return buildErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type");
//    }
//
//    @ExceptionHandler(DataAccessException.class)
//    public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException ex) {
//        logger.error("Database error: {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Database error");
//    }
//
//    @ExceptionHandler(BindException.class)
//    public ResponseEntity<Map<String, String>> handleBindException(BindException ex) {
//        logger.error("Bind error: {}", ex.getMessage());
//        Map<String, String> errors = new HashMap<>();
//        ex.getBindingResult().getFieldErrors().forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
//        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
//    }
//
//    @ExceptionHandler(BadCredentialsException.class)
//    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
//        logger.warn("Unauthorized access attempt");
//        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Invalid username or password");
//    }
//
//    @ExceptionHandler(AccessDeniedException.class)
//    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
//        logger.warn("Access denied: {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.FORBIDDEN, "You do not have permission");
//    }
//
//    @ExceptionHandler(NoHandlerFoundException.class)
//    public ResponseEntity<ErrorResponse> handleNotFound(NoHandlerFoundException ex) {
//        logger.warn("Not Found: {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, "Resource not found");
//    }
//
//    @ExceptionHandler(RuntimeException.class)
//    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException ex) {
//        logger.error("Runtime error: {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//    
//    @ExceptionHandler(IllegalArgumentException.class)
//    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
//        logger.error("Caught IllegalArgumentException: {}", ex.getMessage(), ex); // Log the full stack trace
//        ErrorResponse error = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage());
//        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//    }
//
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<ErrorResponse> handleAll(Exception ex) {
//        logger.error("Unexpected error: {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
//    }
//
//    @ExceptionHandler(MaxUploadSizeExceededException.class)
//    public ResponseEntity<String> handleMaxSizeException(MaxUploadSizeExceededException ex) {
//        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
//                .body("File size exceeds the maximum allowed limit (20MB)");
//    }
//
//    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String message) {
//        ErrorResponse errorResponse = new ErrorResponse(status.value(), status.getReasonPhrase(), message);
//        return new ResponseEntity<>(errorResponse, status);
//    }
//    
//    //=============
//    
//    @ExceptionHandler(GeoDataFetchException.class)
//    public ResponseEntity<ErrorResponse> handleStoreNotFoundException(GeoDataFetchException ex) {
//        logger.error("Store not found: {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    @ExceptionHandler(DuplicateStoreException.class)
//    public ResponseEntity<ErrorResponse> handleDuplicateStoreException(DuplicateStoreException ex) {
//        logger.warn("Duplicate store creation/update attempt: {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage()); // Use CONFLICT (409) for duplicates
//    }
//
//    @ExceptionHandler(InvalidLocationException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidLocationException(InvalidLocationException ex) {
//        logger.warn("Invalid location provided: {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//    
//
//}


//=================================================
//
//package com.rental.globalexception; // Ensure this is the correct package for your handler
//
//import com.rental.dto.ErrorResponse; // Assuming your ErrorResponse DTO is in this package or specified correctly
//
//import jakarta.validation.ConstraintViolation;
//import jakarta.validation.ConstraintViolationException;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.dao.DataAccessException;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.http.converter.HttpMessageNotReadableException;
//import org.springframework.security.access.AccessDeniedException;
//import org.springframework.security.authentication.BadCredentialsException;
//import org.springframework.validation.BindException;
//import org.springframework.validation.FieldError;
//import org.springframework.web.HttpMediaTypeNotSupportedException;
//import org.springframework.web.HttpRequestMethodNotSupportedException;
//import org.springframework.web.bind.MethodArgumentNotValidException;
//import org.springframework.web.bind.MissingServletRequestParameterException;
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import org.springframework.web.bind.annotation.RestControllerAdvice;
//import org.springframework.web.multipart.MaxUploadSizeExceededException;
//import org.springframework.web.servlet.NoHandlerFoundException;
//
//import java.util.HashMap;
//import java.util.Map;
//import java.util.stream.Collectors;
//
//@RestControllerAdvice
//public class GlobalExceptionHandler {
//
//    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
//
//    // --- Standard Spring and Generic Exception Handlers ---
//
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ResponseEntity<Map<String, String>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
//        logger.error("Validation failed (MethodArgumentNotValidException): {}", ex.getMessage());
//        Map<String, String> errors = new HashMap<>();
//        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
//            errors.put(error.getField(), error.getDefaultMessage());
//        }
//        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
//    }
//
//    @ExceptionHandler(ConstraintViolationException.class)
//    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
//        logger.error("Constraint violation (ConstraintViolationException): {}", ex.getMessage());
//        String message = ex.getConstraintViolations().stream()
//                .map(ConstraintViolation::getMessage)
//                .collect(Collectors.joining(", "));
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
//    }
//
//    @ExceptionHandler(MissingServletRequestParameterException.class)
//    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
//        logger.error("Missing parameter (MissingServletRequestParameterException): {}", ex.getParameterName());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Required parameter '" + ex.getParameterName() + "' is missing.");
//    }
//
//    @ExceptionHandler(HttpMessageNotReadableException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidBody(HttpMessageNotReadableException ex) {
//        logger.error("Invalid JSON or request body (HttpMessageNotReadableException): {}", ex.getMessage());
//        String rootCauseMessage = ex.getMostSpecificCause() != null
//                ? ex.getMostSpecificCause().getMessage()
//                : "Malformed JSON request or invalid request body.";
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, rootCauseMessage);
//    }
//
//    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
//    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
//        logger.error("HTTP method not allowed (HttpRequestMethodNotSupportedException): {}", ex.getMethod());
//        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, "Method '" + ex.getMethod() + "' not supported for this endpoint. Supported methods: " + ex.getSupportedHttpMethods());
//    }
//
//    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
//    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
//        logger.error("Unsupported media type (HttpMediaTypeNotSupportedException): {}", ex.getContentType());
//        return buildErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type. Please use '" + ex.getSupportedMediaTypes() + "'");
//    }
//
//    @ExceptionHandler(DataAccessException.class)
//    public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException ex) {
//        logger.error("Database access error (DataAccessException): {}", ex.getMessage(), ex); // Log full stack trace for DB errors
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "A database error occurred. Please try again later.");
//    }
//
//    @ExceptionHandler(BindException.class)
//    public ResponseEntity<Map<String, String>> handleBindException(BindException ex) {
//        logger.error("Data binding error (BindException): {}", ex.getMessage());
//        Map<String, String> errors = new HashMap<>();
//        ex.getBindingResult().getFieldErrors().forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
//        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
//    }
//
//    @ExceptionHandler(BadCredentialsException.class)
//    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
//        logger.warn("Unauthorized access attempt (BadCredentialsException)");
//        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
//    }
//
//    @ExceptionHandler(AccessDeniedException.class)
//    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
//        logger.warn("Access denied (AccessDeniedException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.FORBIDDEN, "You do not have sufficient permissions to access this resource.");
//    }
//
//    @ExceptionHandler(NoHandlerFoundException.class)
//    public ResponseEntity<ErrorResponse> handleNotFound(NoHandlerFoundException ex) {
//        logger.warn("No handler found for request (NoHandlerFoundException): {}", ex.getRequestURL());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, "The requested resource was not found.");
//    }
//    
//    @ExceptionHandler(MaxUploadSizeExceededException.class)
//    public ResponseEntity<ErrorResponse> handleMaxSizeException(MaxUploadSizeExceededException ex) {
//        logger.error("File upload size exceeded (MaxUploadSizeExceededException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.PAYLOAD_TOO_LARGE, "File size exceeds the maximum allowed limit (20MB).");
//    }
//
//    // --- Custom Exception Handlers for Store Service ---
//
//    @ExceptionHandler(StoreNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleStoreNotFoundException(StoreNotFoundException ex) {
//        logger.error("Store not found (StoreNotFoundException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    @ExceptionHandler(DuplicateStoreException.class)
//    public ResponseEntity<ErrorResponse> handleDuplicateStoreException(DuplicateStoreException ex) {
//        logger.warn("Duplicate store creation/update attempt (DuplicateStoreException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
//    }
//
//    @ExceptionHandler(InvalidLocationException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidLocationException(InvalidLocationException ex) {
//        logger.warn("Invalid location provided (InvalidLocationException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    @ExceptionHandler(GeoDataFetchException.class)
//    public ResponseEntity<ErrorResponse> handleGeoDataFetchException(GeoDataFetchException ex) {
//        logger.error("Geographical data fetch failed (GeoDataFetchException): {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to retrieve geographical data: " + ex.getMessage());
//    }
//
//    @ExceptionHandler(InvalidBusinessHoursException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidBusinessHoursException(InvalidBusinessHoursException ex) {
//        logger.warn("Invalid business hours provided (InvalidBusinessHoursException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    // --- Custom Exception Handlers for Delivery Address Service ---
//
//    @ExceptionHandler(UserNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleUserNotFoundException(UserNotFoundException ex) {
//        logger.error("User not found (UserNotFoundException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    @ExceptionHandler(DeliveryAddressNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleDeliveryAddressNotFoundException(DeliveryAddressNotFoundException ex) {
//        logger.error("Delivery address not found (DeliveryAddressNotFoundException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    @ExceptionHandler(DuplicateDeliveryAddressException.class)
//    public ResponseEntity<ErrorResponse> handleDuplicateDeliveryAddressException(DuplicateDeliveryAddressException ex) {
//        logger.warn("Duplicate delivery address attempt (DuplicateDeliveryAddressException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
//    }
//
//    @ExceptionHandler(InvalidDeliveryAddressException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidDeliveryAddressException(InvalidDeliveryAddressException ex) {
//        logger.warn("Invalid delivery address details (InvalidDeliveryAddressException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    @ExceptionHandler(UnauthorizedAddressAccessException.class)
//    public ResponseEntity<ErrorResponse> handleUnauthorizedAddressAccessException(UnauthorizedAddressAccessException ex) {
//        logger.warn("Unauthorized guest address access attempt (UnauthorizedAddressAccessException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
//    }
//
//    @ExceptionHandler(MergeAddressException.class)
//    public ResponseEntity<ErrorResponse> handleMergeAddressException(MergeAddressException ex) {
//        logger.warn("Address merge failed (MergeAddressException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    // --- Custom Exception Handlers for Delivery Distance Rate Service ---
//
//    @ExceptionHandler(DeliveryRateNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleDeliveryRateNotFoundException(DeliveryRateNotFoundException ex) {
//        logger.error("Delivery rate not found (DeliveryRateNotFoundException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    @ExceptionHandler(DuplicateDeliveryRateException.class)
//    public ResponseEntity<ErrorResponse> handleDuplicateDeliveryRateException(DuplicateDeliveryRateException ex) {
//        logger.warn("Duplicate delivery rate creation attempt (DuplicateDeliveryRateException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
//    }
//
//    @ExceptionHandler(InvalidDeliveryRateException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidDeliveryRateException(InvalidDeliveryRateException ex) {
//        logger.warn("Invalid delivery rate details (InvalidDeliveryRateException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    // --- Fallback Handlers (Keep these at the end, from most specific to most general) ---
//
//    // Catches generic IllegalArgumentException if any are still being thrown by other parts of the code
//    @ExceptionHandler(IllegalArgumentException.class)
//    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
//        logger.error("Caught IllegalArgumentException: {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    // Catches any RuntimeException that hasn't been specifically handled by other @ExceptionHandler methods.
//    // Ensure this is after more specific RuntimeException handlers.
//    @ExceptionHandler(RuntimeException.class)
//    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException ex) {
//        logger.error("Unhandled runtime error (RuntimeException): {}", ex.getMessage(), ex);
//        // Be cautious about exposing internal exception messages from RuntimeException to clients
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An internal server error occurred.");
//    }
//    
//    // Catch-all for any other unhandled Exception. This should be the last handler.
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<ErrorResponse> handleAll(Exception ex) {
//        logger.error("An unexpected server error occurred (Exception): {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred. Please try again later.");
//    }
//
//    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String message) {
//        ErrorResponse errorResponse = new ErrorResponse(status.value(), message);
//        return new ResponseEntity<>(errorResponse, status);
//    }
//    
//    @ExceptionHandler(ProductNotFoundException.class)
//    public ResponseEntity<Map<String, String>> handleProductNotFoundException(ProductNotFoundException ex) {
//        Map<String, String> error = new HashMap<>();
//        error.put("error", "Product Not Found");
//        error.put("message", ex.getMessage());
//        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
//    }
//
//    @ExceptionHandler(CostConfigurationException.class)
//    public ResponseEntity<Map<String, String>> handleCostConfigurationException(CostConfigurationException ex) {
//        Map<String, String> error = new HashMap<>();
//        error.put("error", "Cost Configuration Error");
//        error.put("message", ex.getMessage());
//        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
//    }
//
//}

//============================

package com.rental.globalexception;

import com.rental.dto.ErrorResponse;
import com.rental.dto.ResponseBuilder;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        String firstErrorMessage = ex.getBindingResult()
            .getFieldErrors()
            .stream()
            .map(FieldError::getDefaultMessage)
            .findFirst()
            .orElse("Validation failed");

        ErrorResponse errorResponse = new ErrorResponse(
            HttpStatus.BAD_REQUEST.value(),
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            firstErrorMessage
        );

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }






    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        logger.error("Constraint violation (ConstraintViolationException): {}", ex.getMessage());
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining(", "));
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        logger.error("Missing parameter (MissingServletRequestParameterException): {}", ex.getParameterName());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Required parameter '" + ex.getParameterName() + "' is missing.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(HttpMessageNotReadableException ex) {
        logger.error("Invalid JSON or request body (HttpMessageNotReadableException): {}", ex.getMessage());
        String rootCauseMessage = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : "Malformed JSON request or invalid request body.";
        return buildErrorResponse(HttpStatus.BAD_REQUEST, rootCauseMessage);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        logger.error("HTTP method not allowed (HttpRequestMethodNotSupportedException): {}", ex.getMethod());
        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, "Method '" + ex.getMethod() + "' not supported for this endpoint. Supported methods: " + ex.getSupportedHttpMethods());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        logger.error("Unsupported media type (HttpMediaTypeNotSupportedException): {}", ex.getContentType());
        return buildErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type. Please use '" + ex.getSupportedMediaTypes() + "'");
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException ex) {
        logger.error("Database access error (DataAccessException): {}", ex.getMessage(), ex); // Log full stack trace for DB errors
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "A database error occurred. Please try again later.");
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Map<String, String>> handleBindException(BindException ex) {
        logger.error("Data binding error (BindException): {}", ex.getMessage());
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        logger.warn("Unauthorized access attempt (BadCredentialsException)");
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        logger.warn("Access denied (AccessDeniedException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.FORBIDDEN, "You do not have sufficient permissions to access this resource.");
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NoHandlerFoundException ex) {
        logger.warn("No handler found for request (NoHandlerFoundException): {}", ex.getRequestURL());
        return buildErrorResponse(HttpStatus.NOT_FOUND, "The requested resource was not found.");
    }
    
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxSizeException(MaxUploadSizeExceededException ex) {
        logger.error("File upload size exceeded (MaxUploadSizeExceededException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.PAYLOAD_TOO_LARGE, "File size exceeds the maximum allowed limit (20MB).");
    }

    // --- Custom Exception Handlers for Store Service ---

    @ExceptionHandler(StoreNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleStoreNotFoundException(StoreNotFoundException ex) {
        logger.error("Store not found (StoreNotFoundException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateStoreException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateStoreException(DuplicateStoreException ex) {
        logger.warn("Duplicate store creation/update attempt (DuplicateStoreException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidLocationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidLocationException(InvalidLocationException ex) {
        logger.warn("Invalid location provided (InvalidLocationException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(GeoDataFetchException.class)
    public ResponseEntity<ErrorResponse> handleGeoDataFetchException(GeoDataFetchException ex) {
        logger.error("Geographical data fetch failed (GeoDataFetchException): {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to retrieve geographical data: " + ex.getMessage());
    }

    @ExceptionHandler(InvalidBusinessHoursException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBusinessHoursException(InvalidBusinessHoursException ex) {
        logger.warn("Invalid business hours provided (InvalidBusinessHoursException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // --- Custom Exception Handlers for Delivery Address Service ---

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFoundException(UserNotFoundException ex) {
        logger.error("User not found (UserNotFoundException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DeliveryAddressNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeliveryAddressNotFoundException(DeliveryAddressNotFoundException ex) {
        logger.error("Delivery address not found (DeliveryAddressNotFoundException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateDeliveryAddressException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateDeliveryAddressException(DuplicateDeliveryAddressException ex) {
        logger.warn("Duplicate delivery address attempt (DuplicateDeliveryAddressException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidDeliveryAddressException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDeliveryAddressException(InvalidDeliveryAddressException ex) {
        logger.warn("Invalid delivery address details (InvalidDeliveryAddressException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedAddressAccessException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorizedAddressAccessException(UnauthorizedAddressAccessException ex) {
        logger.warn("Unauthorized guest address access attempt (UnauthorizedAddressAccessException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(MergeAddressException.class)
    public ResponseEntity<ErrorResponse> handleMergeAddressException(MergeAddressException ex) {
        logger.warn("Address merge failed (MergeAddressException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DeliveryRateNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeliveryRateNotFoundException(DeliveryRateNotFoundException ex) {
        logger.error("Delivery rate not found (DeliveryRateNotFoundException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateDeliveryRateException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateDeliveryRateException(DuplicateDeliveryRateException ex) {
        logger.warn("Duplicate delivery rate creation attempt (DuplicateDeliveryRateException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidDeliveryRateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDeliveryRateException(InvalidDeliveryRateException ex) {
        logger.warn("Invalid delivery rate details (InvalidDeliveryRateException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProductNotFoundException(ProductNotFoundException ex) {
        logger.error("Product not found (ProductNotFoundException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CostConfigurationException.class)
    public ResponseEntity<ErrorResponse> handleCostConfigurationException(CostConfigurationException ex) {
        logger.error("Cost configuration error (CostConfigurationException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStockException(InsufficientStockException ex) {
        logger.warn("Insufficient stock (InsufficientStockException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DriverNotAvailableException.class)
    public ResponseEntity<ErrorResponse> handleDriverNotAvailableException(DriverNotAvailableException ex) {
        logger.warn("Driver not available (DriverNotAvailableException): {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage()); // Or BAD_REQUEST, depending on your exact scenario
    }


    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
        logger.error("Caught IllegalArgumentException: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException ex) {
        logger.error("Unhandled runtime error (RuntimeException): {}", ex.getMessage(), ex);
        // Be cautious about exposing internal exception messages from RuntimeException to clients
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An internal server error occurred.");
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAll(Exception ex) {
        logger.error("An unexpected server error occurred (Exception): {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred. Please try again later.");
    }

//    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String message) {
//        ErrorResponse errorResponse = new ErrorResponse(status.value(), message);
//        return new ResponseEntity<>(errorResponse, status);
//    }
    
    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String message) {
        ErrorResponse errorResponse = new ErrorResponse(
            status.value(),
            status.getReasonPhrase(),
            message
        );
        return new ResponseEntity<>(errorResponse, status);
    }

        @ExceptionHandler(UsernameNotFoundException.class)
        public ResponseEntity<ErrorResponse> handleUserNotFound(UsernameNotFoundException ex) {
        	return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
        	
        }
        
        @ExceptionHandler(EmailNotFoundException.class)
        public ResponseEntity<ErrorResponse> handleEmailNotFound(EmailNotFoundException ex) {
        	return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
        	
        }
        
        @ExceptionHandler(InvalidTokenException.class)
        public ResponseEntity<ErrorResponse> handleInvalidToken(InvalidTokenException ex) {
        	return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
        	
        }
        
        @ExceptionHandler(PaginationException.class)
        public ResponseEntity<ErrorResponse> handlePagination(PaginationException ex) {
        	return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
        	
        }
        
        @ExceptionHandler(InvalidException.class)
        public ResponseEntity<ErrorResponse> handleInvalid(InvalidException ex) {
        	return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
        	
        }
        
        @ExceptionHandler(SpecificationNotFoundException.class)
        public ResponseEntity<ErrorResponse> handleSpecificationNotFound(SpecificationNotFoundException ex) {
        	return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
        	
        }
        
        @ExceptionHandler(InvalidFileFormatException.class)
        public ResponseEntity<ErrorResponse> handleInvalidFileFormat(InvalidFileFormatException ex) {
        	return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
        	
        }
        
        @ExceptionHandler(FileUploadException.class)
        public ResponseEntity<ErrorResponse> handleFileUpload(FileUploadException ex) {
        	return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
        	
        }
        
        @ExceptionHandler(EmailAlreadyInUseException.class)
        public ResponseEntity<ErrorResponse> handleEmailAlreadyInUse(EmailAlreadyInUseException ex) {
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.BAD_REQUEST.value(),
                    HttpStatus.BAD_REQUEST.getReasonPhrase(),
                    ex.getMessage()
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }

       
        }


    

 
