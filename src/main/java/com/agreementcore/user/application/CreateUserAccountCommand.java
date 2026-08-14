package com.agreementcore.user.application;

import com.agreementcore.user.domain.UserRole;

public record CreateUserAccountCommand(String username, String rawPassword, UserRole role) {
}
