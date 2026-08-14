package com.agreementcore.user.api;

import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.shared.infrastructure.JwtService;
import com.agreementcore.shared.infrastructure.LoginRateLimiter;
import com.agreementcore.user.application.UserAccountApplicationService;
import com.agreementcore.user.domain.UserAccount;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserAccountApplicationService userAccountApplicationService;
    private final JwtService jwtService;
    private final LoginRateLimiter rateLimiter;

    public AuthController(UserAccountApplicationService userAccountApplicationService, JwtService jwtService,
            LoginRateLimiter rateLimiter) {
        this.userAccountApplicationService = userAccountApplicationService;
        this.jwtService = jwtService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        String key = request.username().toLowerCase() + "|" + servletRequest.getRemoteAddr();
        if (rateLimiter.isBlocked(key)) {
            throw new ApplicationException("TOO_MANY_LOGIN_ATTEMPTS",
                    "Too many failed login attempts; try again later");
        }
        Optional<UserAccount> account =
                userAccountApplicationService.verifyCredentials(request.username(), request.password());
        if (account.isEmpty()) {
            rateLimiter.recordFailure(key);
            throw new ApplicationException("INVALID_CREDENTIALS", "Invalid username or password");
        }
        rateLimiter.recordSuccess(key);
        String token = jwtService.issue(account.get());
        return new LoginResponse(token, account.get().username(), account.get().role().name());
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String token, String username, String role) {
    }
}
