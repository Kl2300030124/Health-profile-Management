package com.hms.notification.exception;

import java.time.LocalDateTime;
import java.util.Map;

public class ApiException extends RuntimeException {
    private final int status;
    private final Map<String, String> fieldErrors;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
        this.fieldErrors = null;
    }

    public int getStatus() { return status; }
    public Map<String, String> getFieldErrors() { return fieldErrors; }

    public record ErrorBody(LocalDateTime timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors) {}
}
