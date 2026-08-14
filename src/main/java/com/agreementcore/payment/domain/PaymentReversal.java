package com.agreementcore.payment.domain;

import com.agreementcore.shared.domain.DomainException;

import java.time.Instant;
import java.util.Objects;

public record PaymentReversal(PaymentReversalId id, PaymentId paymentId, String reason, Instant reversedAt) {

    public PaymentReversal {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(paymentId, "paymentId must not be null");
        if (reason == null || reason.isBlank()) {
            throw new DomainException("INVALID_REVERSAL_REASON", "Reversal reason must not be blank");
        }
        reason = reason.strip();
        Objects.requireNonNull(reversedAt, "reversedAt must not be null");
    }
}
