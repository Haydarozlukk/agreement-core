package com.agreementcore.payment.domain;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.agreement.domain.AllocationPlan;
import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class Payment {
    private final PaymentId id;
    private final AgreementId agreementId;
    private final ExternalPaymentReference externalPaymentReference;
    private final Money amount;
    private final LocalDate paymentDate;
    private final Instant recordedAt;
    private final List<PaymentAllocation> allocations;

    private Payment(PaymentId id, AgreementId agreementId,
            ExternalPaymentReference externalPaymentReference, Money amount,
            LocalDate paymentDate, Instant recordedAt, List<PaymentAllocation> allocations) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.agreementId = Objects.requireNonNull(agreementId, "agreementId must not be null");
        this.externalPaymentReference = Objects.requireNonNull(
                externalPaymentReference, "externalPaymentReference must not be null");
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
        this.paymentDate = Objects.requireNonNull(paymentDate, "paymentDate must not be null");
        this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt must not be null");
        this.allocations = List.copyOf(allocations);
    }

    public static Payment record(PaymentId id, AgreementId agreementId,
            ExternalPaymentReference reference, Money amount, LocalDate paymentDate,
            LocalDate asOfDate, Instant recordedAt, AllocationPlan plan) {
        Objects.requireNonNull(paymentDate, "paymentDate must not be null");
        Objects.requireNonNull(asOfDate, "asOfDate must not be null");
        Objects.requireNonNull(plan, "plan must not be null");
        if (paymentDate.isAfter(asOfDate)) {
            throw new DomainException("FUTURE_DATED_PAYMENT", "Payment date must not be in the future");
        }
        if (amount.compareTo(plan.totalAllocated()) != 0) {
            throw new DomainException("PAYMENT_ALLOCATION_MISMATCH",
                    "Payment amount must equal allocation plan total");
        }
        List<PaymentAllocation> allocations = plan.entries().stream()
                .map(entry -> new PaymentAllocation(PaymentAllocationId.random(),
                        entry.installmentId(), entry.amount()))
                .toList();
        return new Payment(id, agreementId, reference, amount, paymentDate, recordedAt, allocations);
    }

    public static Payment restore(PaymentId id, AgreementId agreementId,
            ExternalPaymentReference reference, Money amount, LocalDate paymentDate,
            Instant recordedAt, List<PaymentAllocation> allocations) {
        Money allocationTotal = Money.zero(amount.currency());
        for (PaymentAllocation allocation : allocations) {
            allocationTotal = allocationTotal.add(allocation.amount());
        }
        if (allocationTotal.compareTo(amount) != 0) {
            throw new DomainException("PAYMENT_ALLOCATION_MISMATCH",
                    "Persisted allocations must equal payment amount");
        }
        return new Payment(id, agreementId, reference, amount, paymentDate, recordedAt, allocations);
    }

    public PaymentId id() { return id; }
    public AgreementId agreementId() { return agreementId; }
    public ExternalPaymentReference externalPaymentReference() { return externalPaymentReference; }
    public Money amount() { return amount; }
    public LocalDate paymentDate() { return paymentDate; }
    public Instant recordedAt() { return recordedAt; }
    public List<PaymentAllocation> allocations() { return allocations; }
}
