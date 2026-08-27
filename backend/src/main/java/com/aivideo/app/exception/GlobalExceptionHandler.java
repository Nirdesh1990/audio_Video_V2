package com.aivideo.app.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleTooLarge(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of("errorCode", "FILE_TOO_LARGE", "message", "Uploaded file exceeds the maximum allowed size."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of("errorCode", "INVALID_REQUEST", "message", ex.getMessage()));
    }

    @ExceptionHandler(JobProcessingException.class)
    public ResponseEntity<Map<String, Object>> handleJobProcessing(JobProcessingException ex) {
        return ResponseEntity.unprocessableEntity()
                .body(Map.of("errorCode", ex.getErrorCode(), "message", ex.getMessage(), "retryable", ex.isRetryable()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        log.error("Unhandled error", ex);
        return ResponseEntity.internalServerError()
                .body(Map.of("errorCode", "INTERNAL_ERROR", "message", "An unexpected error occurred."));
    }
}
