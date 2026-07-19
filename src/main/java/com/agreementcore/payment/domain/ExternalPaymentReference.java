package com.agreementcore.payment.domain;

import com.agreementcore.shared.domain.DomainException;

public record ExternalPaymentReference(String value) {
    public ExternalPaymentReference {
        if (value == null || value.isBlank()) {
            throw new DomainException("INVALID_EXTERNAL_PAYMENT_REFERENCE",
                    "External payment reference must not be blank");
        }
        value = value.strip();
        if (value.length() > 100) {
            throw new DomainException("INVALID_EXTERNAL_PAYMENT_REFERENCE",
                    "External payment reference must not exceed 100 characters");
        }
    }
}
