package com.agreementcore.agreement.domain;

import com.agreementcore.shared.domain.DomainException;

public record AgreementNumber(String value) {
    public AgreementNumber {
        if (value == null || value.isBlank()) {
            throw new DomainException("INVALID_AGREEMENT_NUMBER", "Agreement number must not be blank");
        }
        value = value.strip();
    }
}
