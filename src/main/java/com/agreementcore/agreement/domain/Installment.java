package com.agreementcore.agreement.domain;

import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;

import java.time.LocalDate;
import java.util.Objects;

public final class Installment {
    private final InstallmentId id;
    private final int sequenceNumber;
    private final LocalDate dueDate;
    private final Money amount;
    private Money paidAmount;
    private InstallmentStatus status;

    Installment(InstallmentId id, int sequenceNumber, LocalDate dueDate, Money amount) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        if (sequenceNumber <= 0) {
            throw new DomainException("INVALID_INSTALLMENT_SEQUENCE", "Sequence number must be positive");
        }
        this.sequenceNumber = sequenceNumber;
        this.dueDate = Objects.requireNonNull(dueDate, "dueDate must not be null");
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
        if (!amount.isPositive()) {
            throw new DomainException("INVALID_INSTALLMENT_AMOUNT", "Installment amount must be positive");
        }
        this.paidAmount = Money.zero(amount.currency());
        this.status = InstallmentStatus.PENDING;
    }

    public static Installment restore(InstallmentId id, int sequenceNumber, LocalDate dueDate,
            Money amount, Money paidAmount) {
        Installment installment = new Installment(id, sequenceNumber, dueDate, amount);
        Objects.requireNonNull(paidAmount, "paidAmount must not be null");
        if (paidAmount.isGreaterThan(amount)) {
            throw new DomainException("INVALID_PAID_AMOUNT",
                    "Paid amount must not exceed installment amount");
        }
        installment.paidAmount = paidAmount;
        installment.status = paidAmount.isZero() ? InstallmentStatus.PENDING
                : paidAmount.compareTo(amount) == 0
                        ? InstallmentStatus.PAID
                        : InstallmentStatus.PARTIALLY_PAID;
        return installment;
    }

    Money allocate(Money requestedAmount) {
        Objects.requireNonNull(requestedAmount, "requestedAmount must not be null");
        if (!requestedAmount.isPositive()) {
            throw new DomainException("INVALID_PAYMENT_AMOUNT", "Allocation request must be positive");
        }
        Money allocated = requestedAmount.min(remainingAmount());
        paidAmount = paidAmount.add(allocated);
        status = paidAmount.compareTo(amount) == 0
                ? InstallmentStatus.PAID
                : InstallmentStatus.PARTIALLY_PAID;
        return allocated;
    }

    void deallocate(Money amount) {
        Objects.requireNonNull(amount, "amount must not be null");
        if (!amount.isPositive()) {
            throw new DomainException("INVALID_REVERSAL_AMOUNT", "Reversal amount must be positive");
        }
        paidAmount = paidAmount.subtract(amount);
        status = paidAmount.isZero() ? InstallmentStatus.PENDING
                : paidAmount.compareTo(this.amount) == 0
                        ? InstallmentStatus.PAID
                        : InstallmentStatus.PARTIALLY_PAID;
    }

    public Money remainingAmount() { return amount.subtract(paidAmount); }
    public boolean isOpen() { return status != InstallmentStatus.PAID; }

    public boolean isOverdue(LocalDate asOfDate) {
        Objects.requireNonNull(asOfDate, "asOfDate must not be null");
        return dueDate.isBefore(asOfDate) && isOpen();
    }

    public InstallmentId id() { return id; }
    public int sequenceNumber() { return sequenceNumber; }
    public LocalDate dueDate() { return dueDate; }
    public Money amount() { return amount; }
    public Money paidAmount() { return paidAmount; }
    public InstallmentStatus status() { return status; }
}
