package com.agreementcore.payment.domain;

import com.agreementcore.agreement.domain.InstallmentId;
import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;

import java.util.Objects;

public record PaymentAllocation(PaymentAllocationId id, InstallmentId installmentId, Money amount) {
    public PaymentAllocation {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(installmentId, "installmentId must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (!amount.isPositive()) {
            throw new DomainException("INVALID_ALLOCATION", "Payment allocation must be positive");
        }
    }
}
