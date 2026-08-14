package com.agreementcore.user.domain;

import java.util.Objects;
import java.util.UUID;

public record UserId(UUID value) {

    public UserId {
        Objects.requireNonNull(value, "user id must not be null");
    }

    public static UserId random() {
        return new UserId(UUID.randomUUID());
    }
}
