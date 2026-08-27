package com.aivideo.app.exception;

/** Thrown for any pipeline stage failure; carries a structured error code from instructions.md section 31. */
public class JobProcessingException extends RuntimeException {

    private final String errorCode;
    private final boolean retryable;

    public JobProcessingException(String errorCode, String message, boolean retryable) {
        super(message);
        this.errorCode = errorCode;
        this.retryable = retryable;
    }

    public JobProcessingException(String errorCode, String message, Throwable cause, boolean retryable) {
        super(message, cause);
        this.errorCode = errorCode;
        this.retryable = retryable;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
