package com.agreementcore.agreement.domain;

import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;

import java.util.List;
import java.util.Objects;

public record AllocationPlan(Money totalAllocated, List<Entry> entries) {
    public AllocationPlan {
        Objects.requireNonNull(totalAllocated, "totalAllocated must not be null");
        entries = List.copyOf(Objects.requireNonNull(entries, "entries must not be null"));
        if (entries.isEmpty()) {
            throw new DomainException("EMPTY_ALLOCATION_PLAN", "Allocation plan must contain entries");
        }
        Money sum = Money.zero(totalAllocated.currency());
        for (Entry entry : entries) {
            sum = sum.add(entry.amount());
        }
        if (sum.compareTo(totalAllocated) != 0) {
            throw new DomainException("ALLOCATION_TOTAL_MISMATCH",
                    "Allocation entries must equal the allocated total");
        }
    }

    public record Entry(InstallmentId installmentId, Money amount) {
        public Entry {
            Objects.requireNonNull(installmentId, "installmentId must not be null");
            Objects.requireNonNull(amount, "amount must not be null");
            if (!amount.isPositive()) {
                throw new DomainException("INVALID_ALLOCATION", "Allocation amount must be positive");
            }
        }
    }
}
