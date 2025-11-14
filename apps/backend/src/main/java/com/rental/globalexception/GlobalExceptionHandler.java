package com.rental.globalexception;

import com.rental.dto.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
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
import org.springframework.web.context.request.WebRequest;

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

    @ExceptionHandler(DriverNotAvailableException.class)
    public ResponseEntity<ErrorResponse> handleDriverNotAvailableException(DriverNotAvailableException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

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

@ExceptionHandler(BadRequestException.class)
public ResponseEntity<?> handleBadRequest(BadRequestException ex) {
	logger.warn("BadRequestException: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
}


//TOTP invalid or recovery invalid
@ExceptionHandler(InvalidMfaCodeException.class)
public ResponseEntity<ErrorResponse> handleInvalidMfaCode(InvalidMfaCodeException ex) {
    logger.info("Invalid MFA code: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
}

// Challenge token doesn't exist
@ExceptionHandler(MfaChallengeNotFoundException.class)
public ResponseEntity<ErrorResponse> handleMfaChallengeNotFound(MfaChallengeNotFoundException ex) {
    logger.warn("MFA challenge not found: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
}

// Challenge expired or already used or state mismatch
@ExceptionHandler(MfaChallengeExpiredException.class)
public ResponseEntity<ErrorResponse> handleMfaChallengeExpired(MfaChallengeExpiredException ex) {
    logger.warn("MFA challenge expired/invalid: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
}

// User didn't send code or recoveryCode
@ExceptionHandler(BadMfaRequestException.class)
public ResponseEntity<ErrorResponse> handleBadMfaRequest(BadMfaRequestException ex) {
    logger.warn("Bad MFA request: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
}

// 2FA setup issues
@ExceptionHandler(TwoFactorAlreadyEnabledException.class)
public ResponseEntity<ErrorResponse> handleTfaAlreadyEnabled(TwoFactorAlreadyEnabledException ex) {
    logger.warn("2FA already enabled: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
}

@ExceptionHandler(TwoFactorNotEnabledException.class)
public ResponseEntity<ErrorResponse> handleTfaNotEnabled(TwoFactorNotEnabledException ex) {
    logger.warn("2FA not initialized: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
}

@ExceptionHandler(TwoFactorSetupException.class)
public ResponseEntity<ErrorResponse> handleTfaSetupError(TwoFactorSetupException ex) {
    logger.error("2FA setup error: {}", ex.getMessage(), ex);
    return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to start 2FA setup.");
}

@ExceptionHandler(RecoveryCodeInvalidException.class)
public ResponseEntity<ErrorResponse> handleRecoveryInvalid(RecoveryCodeInvalidException ex) {
    logger.warn("Recovery code invalid: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
}

@ExceptionHandler(SkuAlreadyExistException.class)
public ResponseEntity<ErrorResponse> handleSkuAlreadyExistException(SkuAlreadyExistException ex) {
    return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
}

@ExceptionHandler(DataIntegrityViolationException.class)
public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex, WebRequest request) {
//    String message = "Duplicate entry: SKU must be unique.";
    return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
}

@ExceptionHandler(ReferralConfigNotFoundException.class)
public ResponseEntity<ErrorResponse> handleReferralConfigNotFoundException(ReferralConfigNotFoundException ex, WebRequest request) {
//    String message = "Duplicate entry: SKU must be unique.";
    return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
}

@ExceptionHandler(IllegalStateException.class)
public ResponseEntity<ErrorResponse> handleIllegalStateException(IllegalStateException ex) {
    logger.warn("Illegal state exception: {}", ex.getMessage());
    return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
}

}

