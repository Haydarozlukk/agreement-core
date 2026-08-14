package com.agreementcore.shared.api;

import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.shared.domain.DomainException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApplicationException.class)
    ProblemDetail handleApplication(ApplicationException error, HttpServletRequest request) {
        HttpStatus status = applicationStatus(error.code());
        return problem(status, error.code(), error.getMessage(), request);
    }

    @ExceptionHandler(DomainException.class)
    ProblemDetail handleDomain(DomainException error, HttpServletRequest request) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, error.code(), error.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException error, HttpServletRequest request) {
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "REQUEST_VALIDATION_FAILED",
                "Request validation failed", request);
        List<Map<String, String>> violations = error.getBindingResult().getFieldErrors().stream()
                .map(item -> Map.of("field", item.getField(), "message",
                        item.getDefaultMessage() == null ? "invalid value" : item.getDefaultMessage()))
                .toList();
        detail.setProperty("violations", violations);
        return detail;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadable(HttpMessageNotReadableException error, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Request body is missing or malformed", request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail handleOptimisticLock(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "CONCURRENT_AGREEMENT_UPDATE",
                "Agreement was changed by another request; reload it before retrying", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrity(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "DATA_INTEGRITY_CONFLICT",
                "The request conflicts with an existing unique or relational record", request);
    }

    private HttpStatus applicationStatus(String code) {
        if (code.endsWith("_NOT_FOUND")) return HttpStatus.NOT_FOUND;
        if (code.contains("ALREADY_EXISTS") || code.contains("DUPLICATE") || code.contains("ALREADY_REVERSED")) {
            return HttpStatus.CONFLICT;
        }
        if (code.equals("INVALID_PAGE_REQUEST")) return HttpStatus.BAD_REQUEST;
        if (code.equals("INVALID_CREDENTIALS")) return HttpStatus.UNAUTHORIZED;
        if (code.equals("TOO_MANY_LOGIN_ATTEMPTS")) return HttpStatus.TOO_MANY_REQUESTS;
        if (code.equals("STRIPE_NOT_CONFIGURED")) return HttpStatus.SERVICE_UNAVAILABLE;
        return HttpStatus.UNPROCESSABLE_ENTITY;
    }

    private ProblemDetail problem(HttpStatus status, String code, String message,
            HttpServletRequest request) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(title(code));
        detail.setType(URI.create("urn:agreement-core:problem:" + code.toLowerCase().replace('_', '-')));
        detail.setInstance(URI.create(request.getRequestURI()));
        detail.setProperty("errorCode", code);
        return detail;
    }

    private String title(String code) {
        String normalized = code.toLowerCase().replace('_', ' ');
        return Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
    }
}
