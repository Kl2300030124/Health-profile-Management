package com.hms.patient.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiException.ErrorBody> handleApi(ApiException ex, HttpServletRequest request) {
        HttpStatus s = HttpStatus.resolve(ex.getStatus());
        return ResponseEntity.status(ex.getStatus()).body(new ApiException.ErrorBody(
                LocalDateTime.now(), ex.getStatus(), s != null ? s.getReasonPhrase() : "Error",
                ex.getMessage(), request.getRequestURI(), ex.getFieldErrors()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiException.ErrorBody> handleAny(Exception ex, HttpServletRequest request) {
        return ResponseEntity.status(500).body(new ApiException.ErrorBody(
                LocalDateTime.now(), 500, "Internal Server Error",
                ex.getMessage(), request.getRequestURI(), null));
    }
}
