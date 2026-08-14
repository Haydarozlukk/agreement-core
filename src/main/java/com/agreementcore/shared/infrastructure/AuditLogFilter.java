package com.agreementcore.shared.infrastructure;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;

/**
 * Records mutating requests (who did what, to which path, with what result) for after-the-fact
 * review. Registered on the Spring Security filter chain, after JWT authentication, so the
 * SecurityContext is already populated when a request is attributable to a user.
 */
public class AuditLogFilter extends OncePerRequestFilter {
    private static final Set<String> AUDITED_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final SpringDataAuditLogRepository repository;
    private final Clock clock;

    public AuditLogFilter(SpringDataAuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        filterChain.doFilter(request, response);
        if (!AUDITED_METHODS.contains(request.getMethod())) {
            return;
        }
        AuditLogJpaEntity entity = new AuditLogJpaEntity();
        entity.id = UUID.randomUUID();
        entity.occurredAt = clock.instant();
        entity.username = currentUsername();
        entity.httpMethod = request.getMethod();
        entity.path = request.getRequestURI();
        entity.statusCode = response.getStatus();
        entity.remoteAddress = request.getRemoteAddr();
        repository.save(entity);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "anonymous";
        }
        return authentication.getName();
    }
}
