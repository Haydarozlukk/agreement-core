package com.agreementcore.agreement.domain;

import java.util.Objects;
import java.util.UUID;

public record AgreementId(UUID value) {
    public AgreementId { Objects.requireNonNull(value, "agreement id must not be null"); }
    public static AgreementId random() { return new AgreementId(UUID.randomUUID()); }
}

