package com.agreementcore.user.api;

import com.agreementcore.user.application.CreateUserAccountCommand;
import com.agreementcore.user.application.UserAccountApplicationService;
import com.agreementcore.user.domain.UserAccount;
import com.agreementcore.user.domain.UserRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Staff account management. Restricted to ADMIN by {@code SecurityConfiguration}. */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserAccountApplicationService service;

    public UserController(UserAccountApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserAccount account = service.create(
                new CreateUserAccountCommand(request.username(), request.password(), request.role()));
        return ResponseEntity.created(URI.create("/api/users/" + account.id().value()))
                .body(UserResponse.from(account));
    }

    @GetMapping
    public List<UserResponse> list() {
        return service.list().stream().map(UserResponse::from).toList();
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Size(min = 10, max = 200) String password,
            @NotNull UserRole role) {
    }

    public record UserResponse(UUID id, String username, String role, boolean active, Instant createdAt) {
        static UserResponse from(UserAccount account) {
            return new UserResponse(account.id().value(), account.username(), account.role().name(),
                    account.active(), account.createdAt());
        }
    }
}
