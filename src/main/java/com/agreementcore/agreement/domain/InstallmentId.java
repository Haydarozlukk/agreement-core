package com.agreementcore.agreement.domain;

import java.util.Objects;
import java.util.UUID;

public record InstallmentId(UUID value) {
    public InstallmentId { Objects.requireNonNull(value, "installment id must not be null"); }
    public static InstallmentId random() { return new InstallmentId(UUID.randomUUID()); }
}

