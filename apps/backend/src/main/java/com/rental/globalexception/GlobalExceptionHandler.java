//
//package com.rental.globalexception;
//
//import com.rental.dto.ErrorResponse;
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
//import org.springframework.security.core.userdetails.UsernameNotFoundException;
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
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
//        String firstErrorMessage = ex.getBindingResult()
//            .getFieldErrors()
//            .stream()
//            .map(FieldError::getDefaultMessage)
//            .findFirst()
//            .orElse("Validation failed");
//
//        logger.warn("Validation failed (MethodArgumentNotValidException): {}", firstErrorMessage);
//        // Use the buildErrorResponse helper method
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, firstErrorMessage);
//    }
//
//    @ExceptionHandler(ConstraintViolationException.class)
//    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
//        logger.error("Constraint violation (ConstraintViolationException): {}", ex.getMessage());
//        String message = ex.getConstraintViolations().stream()
//            .map(ConstraintViolation::getMessage)
//            .collect(Collectors.joining(", "));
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
//            ? ex.getMostSpecificCause().getMessage()
//            : "Malformed JSON request or invalid request body.";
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
//        logger.error("Database access error (DataAccessException): {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "A database error occurred. Please try again later.");
//    }
//
//    @ExceptionHandler(BindException.class)
//    public ResponseEntity<Map<String, String>> handleBindException(BindException ex) {
//        logger.error("Data binding error (BindException): {}", ex.getMessage());
//        Map<String, String> errors = new HashMap<>();
//        ex.getBindingResult().getFieldErrors().forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
//        // Note: This one returns Map<String, String>, not ErrorResponse, adjust if needed for full consistency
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
//    @ExceptionHandler(ProductNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleProductNotFoundException(ProductNotFoundException ex) {
//        logger.error("Product not found (ProductNotFoundException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    @ExceptionHandler(CostConfigurationException.class)
//    public ResponseEntity<ErrorResponse> handleCostConfigurationException(CostConfigurationException ex) {
//        logger.error("Cost configuration error (CostConfigurationException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    @ExceptionHandler(InsufficientStockException.class)
//    public ResponseEntity<ErrorResponse> handleInsufficientStockException(InsufficientStockException ex) {
//        logger.warn("Insufficient stock (InsufficientStockException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    @ExceptionHandler(DriverNotAvailableException.class)
//    public ResponseEntity<ErrorResponse> handleDriverNotAvailableException(DriverNotAvailableException ex) {
//        logger.warn("Driver not available (DriverNotAvailableException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    // --- Custom Exception Handlers for Delivery Slot Config ---
//    @ExceptionHandler(DeliverySlotConfigNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleDeliverySlotConfigNotFoundException(DeliverySlotConfigNotFoundException ex) {
//        logger.error("Delivery slot configuration not found (DeliverySlotConfigNotFoundException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//
//    @ExceptionHandler(DuplicateDeliverySlotConfigException.class)
//    public ResponseEntity<ErrorResponse> handleDuplicateDeliverySlotConfigException(DuplicateDeliverySlotConfigException ex) {
//        logger.warn("Duplicate delivery slot configuration attempt (DuplicateDeliverySlotConfigException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
//    }
//
//    @ExceptionHandler(InvalidDeliverySlotConfigException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidDeliverySlotConfigException(InvalidDeliverySlotConfigException ex) {
//        logger.warn("Invalid delivery slot configuration details (InvalidDeliverySlotConfigException): {}", ex.getMessage());
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//
//    @ExceptionHandler(IllegalArgumentException.class)
//    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
//        logger.error("Caught IllegalArgumentException: {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
//    @ExceptionHandler(RuntimeException.class)
//    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException ex) {
//        logger.error("Unhandled runtime error (RuntimeException): {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An internal server error occurred.");
//    }
//    
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<ErrorResponse> handleAll(Exception ex) {
//        logger.error("An unexpected server error occurred (Exception): {}", ex.getMessage(), ex);
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred. Please try again later.");
//    }
//
//    /**
//     * Helper method to build a consistent ErrorResponse.
//     * @param status The HTTP status.
//     * @param message The detailed error message.
//     * @return ResponseEntity containing the ErrorResponse.
//     */
//    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String message) {
//        ErrorResponse errorResponse = new ErrorResponse(
//            status.value(),
//            status.getReasonPhrase(), // Use the reason phrase for the 'error' field
//            message
//        );
//        return new ResponseEntity<>(errorResponse, status);
//    }
//
//    @ExceptionHandler(UsernameNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleUserNotFound(UsernameNotFoundException ex) {
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//    
//    @ExceptionHandler(EmailNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleEmailNotFound(EmailNotFoundException ex) {
//        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//    }
//    
//    @ExceptionHandler(InvalidTokenException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidToken(InvalidTokenException ex) {
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//    
//    @ExceptionHandler(PaginationException.class)
//    public ResponseEntity<ErrorResponse> handlePagination(PaginationException ex) {
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//    
//    @ExceptionHandler(InvalidException.class)
//    public ResponseEntity<ErrorResponse> handleInvalid(InvalidException ex) {
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//    
//    @ExceptionHandler(SpecificationNotFoundException.class)
//    public ResponseEntity<ErrorResponse> handleSpecificationNotFound(SpecificationNotFoundException ex) {
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//    
//    @ExceptionHandler(InvalidFileFormatException.class)
//    public ResponseEntity<ErrorResponse> handleInvalidFileFormat(InvalidFileFormatException ex) {
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//    
//    @ExceptionHandler(FileUploadException.class)
//    public ResponseEntity<ErrorResponse> handleFileUpload(FileUploadException ex) {
//        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
//    }
//    
//    @ExceptionHandler(EmailAlreadyInUseException.class)
//    public ResponseEntity<ErrorResponse> handleEmailAlreadyInUse(EmailAlreadyInUseException ex) {
//        // This can directly use buildErrorResponse now
//        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
//    }
//
////============Contact Us==========
//
//@ExceptionHandler(ContactUsAlreadyExistsException.class)
//public ResponseEntity<ErrorResponse> handleContactUsExists(ContactUsAlreadyExistsException ex) {
//    return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
//}
//
//@ExceptionHandler(ContactUsNotFoundException.class)
//public ResponseEntity<ErrorResponse> handleContactUsNotFound(ContactUsNotFoundException ex) {
//    return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//}
//
//@ExceptionHandler(ContactFormFieldNotFoundException.class)
//public ResponseEntity<ErrorResponse> handleContactFieldNotFound(ContactFormFieldNotFoundException ex) {
//    return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//}
//
//@ExceptionHandler(AboutUsAlreadyExistsException.class)
//public ResponseEntity<ErrorResponse> handleAboutUsExists(AboutUsAlreadyExistsException ex) {
//    return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
//}
//
//@ExceptionHandler(AboutUsNotFoundException.class)
//public ResponseEntity<ErrorResponse> handleAboutUsNotFound(AboutUsNotFoundException ex) {
//    return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
//}
//
//}
//    
//
// 


package com.rental.globalexception;

import com.rental.dto.ErrorResponse;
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
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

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
        logger.warn("Validation failed: {}", firstErrorMessage);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, firstErrorMessage);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining(", "));
        logger.warn("Constraint violation: {}", message);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String msg = "Parameter '" + ex.getName() + "' has invalid value '" + ex.getValue() + "'. Expected type: " +
                     (ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");
        logger.warn("Type mismatch: {}", msg);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, msg);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        logger.warn("Missing parameter: {}", ex.getParameterName());
        return buildErrorResponse(HttpStatus.BAD_REQUEST,
                "Required parameter '" + ex.getParameterName() + "' is missing.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(HttpMessageNotReadableException ex) {
        String rootCauseMessage = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : "Malformed JSON request or invalid request body.";
        logger.warn("Invalid body: {}", rootCauseMessage);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, rootCauseMessage);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        String msg = "Method '" + ex.getMethod() + "' not supported. Supported: " + ex.getSupportedHttpMethods();
        logger.warn("Method not allowed: {}", msg);
        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, msg);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        String msg = "Unsupported media type. Supported: " + ex.getSupportedMediaTypes();
        logger.warn("Unsupported media type: {}", msg);
        return buildErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, msg);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException ex) {
        logger.error("Database access error", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "A database error occurred. Please try again later.");
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Map<String, String>> handleBindException(BindException ex) {
        logger.warn("Bind exception: {}", ex.getMessage());
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
           .forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        logger.warn("Bad credentials");
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        logger.warn("Access denied: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.FORBIDDEN,
                "You do not have sufficient permissions to access this resource.");
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NoHandlerFoundException ex) {
        logger.warn("No handler found: {}", ex.getRequestURL());
        return buildErrorResponse(HttpStatus.NOT_FOUND, "The requested resource was not found.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxSizeException(MaxUploadSizeExceededException ex) {
        logger.warn("Upload too large");
        return buildErrorResponse(HttpStatus.PAYLOAD_TOO_LARGE,
                "File size exceeds the maximum allowed limit (20MB).");
    }

    /* ----------------------- Custom: Auth / Common ----------------------- */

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

    @ExceptionHandler(EmailAlreadyInUseException.class)
    public ResponseEntity<ErrorResponse> handleEmailAlreadyInUse(EmailAlreadyInUseException ex) {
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
    

    // 400s for validation/stock problems
    @ExceptionHandler(QuantityException.class)
    public ResponseEntity<ErrorResponse> handleQuantity(QuantityException ex) {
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

    /* ----------------------- Custom: Store ----------------------- */

    @ExceptionHandler(StoreNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleStoreNotFoundException(StoreNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateStoreException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateStoreException(DuplicateStoreException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidLocationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidLocationException(InvalidLocationException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(GeoDataFetchException.class)
    public ResponseEntity<ErrorResponse> handleGeoDataFetchException(GeoDataFetchException ex) {
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "Failed to retrieve geographical data: " + ex.getMessage());
    }

    @ExceptionHandler(InvalidBusinessHoursException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBusinessHoursException(InvalidBusinessHoursException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /* ----------------------- Custom: Delivery Address ----------------------- */

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFoundException(UserNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DeliveryAddressNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeliveryAddressNotFoundException(DeliveryAddressNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateDeliveryAddressException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateDeliveryAddressException(DuplicateDeliveryAddressException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidDeliveryAddressException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDeliveryAddressException(InvalidDeliveryAddressException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedAddressAccessException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorizedAddressAccessException(UnauthorizedAddressAccessException ex) {
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(MergeAddressException.class)
    public ResponseEntity<ErrorResponse> handleMergeAddressException(MergeAddressException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /* ----------------------- Custom: Delivery Rate ----------------------- */

    @ExceptionHandler(DeliveryRateNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeliveryRateNotFoundException(DeliveryRateNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateDeliveryRateException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateDeliveryRateException(DuplicateDeliveryRateException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidDeliveryRateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDeliveryRateException(InvalidDeliveryRateException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /* ----------------------- Custom: Product / Cost ----------------------- */

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProductNotFoundException(ProductNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CostConfigurationException.class)
    public ResponseEntity<ErrorResponse> handleCostConfigurationException(CostConfigurationException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStockException(InsufficientStockException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /* ----------------------- Custom: Driver ----------------------- */

    @ExceptionHandler(DriverNotAvailableException.class)
    public ResponseEntity<ErrorResponse> handleDriverNotAvailableException(DriverNotAvailableException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /* ----------------------- Custom: Delivery Slot Config ----------------------- */

    @ExceptionHandler(DeliverySlotConfigNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeliverySlotConfigNotFoundException(DeliverySlotConfigNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateDeliverySlotConfigException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateDeliverySlotConfigException(DuplicateDeliverySlotConfigException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidDeliverySlotConfigException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDeliverySlotConfigException(InvalidDeliverySlotConfigException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /* ----------------------- Custom: Rental Module ----------------------- */

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException ex) {
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(CartEmptyException.class)
    public ResponseEntity<ErrorResponse> handleCartEmpty(CartEmptyException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDateRange(InvalidDateRangeException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidSlotLabelException.class)
    public ResponseEntity<ErrorResponse> handleInvalidSlotLabel(InvalidSlotLabelException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(SlotOutOfServiceHoursException.class)
    public ResponseEntity<ErrorResponse> handleSlotOutOfService(SlotOutOfServiceHoursException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidSlotDurationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidSlotDuration(InvalidSlotDurationException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(AddressNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAddressNotFound(AddressNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(OutOfDeliveryRangeException.class)
    public ResponseEntity<ErrorResponse> handleOutOfDeliveryRange(OutOfDeliveryRangeException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DeliveryChargeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeliveryChargeNotFound(DeliveryChargeNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(PaymentAmountMismatchException.class)
    public ResponseEntity<ErrorResponse> handlePaymentAmountMismatch(PaymentAmountMismatchException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(RentalOrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRentalOrderNotFound(RentalOrderNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /* ----------------------- Contact Us / About Us ----------------------- */

    @ExceptionHandler(ContactUsAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleContactUsExists(ContactUsAlreadyExistsException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ContactUsNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleContactUsNotFound(ContactUsNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ContactFormFieldNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleContactFieldNotFound(ContactFormFieldNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(AboutUsAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleAboutUsExists(AboutUsAlreadyExistsException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(AboutUsNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAboutUsNotFound(AboutUsNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /* ----------------------- Fallbacks ----------------------- */

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
        logger.error("IllegalArgumentException", ex);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException ex) {
        logger.error("Unhandled runtime error", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "An internal server error occurred.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAll(Exception ex) {
        logger.error("Unexpected error", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please try again later.");
    }

    /* ----------------------- Helper ----------------------- */

    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String message) {
        ErrorResponse errorResponse = new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                message
        );
        return new ResponseEntity<>(errorResponse, status);
    }
    
    @ExceptionHandler(WeeklyRateConfigNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleWeeklyRateConfigNotFound(WeeklyRateConfigNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(RentalOrderItemNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRentalOrderItemNotFoundException(RentalOrderItemNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }
    
    
    @ExceptionHandler(WeeklyRateConfigAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleWeeklyRateConfigAlreadyExists(WeeklyRateConfigAlreadyExistsException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }
    

@ExceptionHandler(org.hibernate.LazyInitializationException.class)
public ResponseEntity<ErrorResponse> handleLazyInit(org.hibernate.LazyInitializationException ex) {
    logger.error("LazyInitializationException: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "A server error occurred while loading data. Please retry.");
}

@ExceptionHandler(org.hibernate.HibernateException.class)
public ResponseEntity<ErrorResponse> handleHibernate(org.hibernate.HibernateException ex) {
    logger.error("HibernateException: {}", ex.getMessage(), ex);
    return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Database interaction failed. Please try again later.");
}

}

