package com.agreementcore.agreement.domain;

import com.agreementcore.shared.domain.DomainException;

public record CancellationReason(String value) {
    public CancellationReason {
        if (value == null || value.isBlank()) {
            throw new DomainException("INVALID_CANCELLATION_REASON", "Cancellation reason must not be blank");
        }
        value = value.strip();
        if (value.length() > 500) {
            throw new DomainException("INVALID_CANCELLATION_REASON", "Cancellation reason must not exceed 500 characters");
        }
    }
}
