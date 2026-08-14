package com.agreementcore.payment.domain;

import java.util.Objects;
import java.util.UUID;

public record PaymentReversalId(UUID value) {

    public PaymentReversalId {
        Objects.requireNonNull(value, "payment reversal id must not be null");
    }

    public static PaymentReversalId random() {
        return new PaymentReversalId(UUID.randomUUID());
    }
}
