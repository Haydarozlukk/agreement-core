package com.agreementcore.shared.infrastructure;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;

import java.io.IOException;
import java.net.URI;

/**
 * Security-filter-level rejections never reach {@code ApiExceptionHandler} (Spring MVC's
 * exception resolution runs after the filter chain), so 401/403 responses are shaped into the
 * same RFC 9457 problem+json format here instead.
 */
final class ProblemDetailWriter {

    private ProblemDetailWriter() {
    }

    static void write(HttpServletResponse response, HttpServletRequest request, HttpStatus status,
            String code, String message, ObjectMapper objectMapper) throws IOException {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setType(URI.create("urn:agreement-core:problem:" + code.toLowerCase().replace('_', '-')));
        detail.setInstance(URI.create(request.getRequestURI()));
        detail.setProperty("errorCode", code);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), detail);
    }
}
