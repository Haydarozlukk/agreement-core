package com.agreementcore.payment.domain;

import java.util.Objects;
import java.util.UUID;

public record PaymentAllocationId(UUID value) {
    public PaymentAllocationId { Objects.requireNonNull(value, "payment allocation id must not be null"); }
    public static PaymentAllocationId random() { return new PaymentAllocationId(UUID.randomUUID()); }
}
