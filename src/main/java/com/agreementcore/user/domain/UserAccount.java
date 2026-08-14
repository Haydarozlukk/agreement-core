package com.agreementcore.user.domain;

import com.agreementcore.shared.domain.DomainException;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

public final class UserAccount {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");

    private final UserId id;
    private final String username;
    private final String passwordHash;
    private final UserRole role;
    private final Instant createdAt;
    private boolean active;

    private UserAccount(UserId id, String username, String passwordHash, UserRole role,
            boolean active, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.username = requireUsername(username);
        this.passwordHash = requireText(passwordHash, "password hash");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.active = active;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public static UserAccount create(UserId id, String username, String passwordHash, UserRole role,
            Instant createdAt) {
        return new UserAccount(id, username, passwordHash, role, true, createdAt);
    }

    public static UserAccount restore(UserId id, String username, String passwordHash, UserRole role,
            boolean active, Instant createdAt) {
        return new UserAccount(id, username, passwordHash, role, active, createdAt);
    }

    public void deactivate() {
        active = false;
    }

    public UserId id() { return id; }
    public String username() { return username; }
    public String passwordHash() { return passwordHash; }
    public UserRole role() { return role; }
    public boolean active() { return active; }
    public Instant createdAt() { return createdAt; }

    private static String requireUsername(String value) {
        String trimmed = requireText(value, "username").toLowerCase();
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new DomainException("INVALID_USER_ACCOUNT",
                    "username must be 3-50 characters of letters, digits, dot, underscore, or hyphen");
        }
        return trimmed;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException("INVALID_USER_ACCOUNT", field + " must not be blank");
        }
        return value.strip();
    }
}
