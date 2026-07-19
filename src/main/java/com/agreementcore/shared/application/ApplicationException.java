package com.agreementcore.shared.application;

import java.util.Objects;

public final class ApplicationException extends RuntimeException {
    private final String code;
    public ApplicationException(String code, String message) {
        super(message);
        this.code = Objects.requireNonNull(code, "code must not be null");
    }
    public String code() { return code; }
}
