// src/main/java/com/ExamSeure102/security/AccessDeniedAdvice.java
package com.ExamSeure102.security;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;

@RestControllerAdvice
public class AccessDeniedAdvice {
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> onDenied(AccessDeniedException ex) {
        return ResponseEntity.status(403).body(Map.of("error", "Forbidden: admin role required"));
    }
}
