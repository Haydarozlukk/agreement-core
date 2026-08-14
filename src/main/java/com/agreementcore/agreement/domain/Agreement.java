package com.agreementcore.agreement.domain;

import com.agreementcore.customer.domain.CustomerId;
import com.agreementcore.shared.domain.DomainException;
import com.agreementcore.shared.domain.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class Agreement {
    public static final int MAX_INSTALLMENTS = 120;

    private final AgreementId id;
    private final AgreementNumber agreementNumber;
    private final CustomerId customerId;
    private final Money totalAmount;
    private final LocalDate agreementDate;
    private final LocalDate firstDueDate;
    private final int installmentCount;
    private final Instant createdAt;
    private final List<Installment> installments = new ArrayList<>();
    private AgreementLifecycleStatus lifecycleStatus;
    private Instant activatedAt;
    private Instant closedAt;
    private Instant cancelledAt;
    private CancellationReason cancellationReason;

    private Agreement(AgreementId id, AgreementNumber agreementNumber, CustomerId customerId,
            Money totalAmount, LocalDate agreementDate, LocalDate firstDueDate,
            int installmentCount, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.agreementNumber = Objects.requireNonNull(agreementNumber, "agreementNumber must not be null");
        this.customerId = Objects.requireNonNull(customerId, "customerId must not be null");
        this.totalAmount = Objects.requireNonNull(totalAmount, "totalAmount must not be null");
        if (!totalAmount.isPositive()) {
            throw new DomainException("INVALID_AGREEMENT_AMOUNT", "Agreement amount must be positive");
        }
        this.agreementDate = Objects.requireNonNull(agreementDate, "agreementDate must not be null");
        this.firstDueDate = Objects.requireNonNull(firstDueDate, "firstDueDate must not be null");
        if (firstDueDate.isBefore(agreementDate)) {
            throw new DomainException("INVALID_FIRST_DUE_DATE", "First due date must not be before agreement date");
        }
        if (installmentCount <= 0 || installmentCount > MAX_INSTALLMENTS) {
            throw new DomainException("INVALID_INSTALLMENT_COUNT",
                    "Installment count must be between 1 and " + MAX_INSTALLMENTS);
        }
        BigDecimal minorUnits = totalAmount.amount().movePointRight(Money.SCALE);
        if (minorUnits.compareTo(BigDecimal.valueOf(installmentCount)) < 0) {
            throw new DomainException("AMOUNT_TOO_SMALL_FOR_INSTALLMENTS",
                    "Agreement amount must contain at least one minor unit per installment");
        }
        this.installmentCount = installmentCount;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.lifecycleStatus = AgreementLifecycleStatus.DRAFT;
    }

    public static Agreement draft(AgreementId id, AgreementNumber agreementNumber, CustomerId customerId,
            Money totalAmount, LocalDate agreementDate, LocalDate firstDueDate,
            int installmentCount, Instant createdAt) {
        return new Agreement(id, agreementNumber, customerId, totalAmount, agreementDate,
                firstDueDate, installmentCount, createdAt);
    }

    public static Agreement restore(AgreementId id, AgreementNumber agreementNumber, CustomerId customerId,
            Money totalAmount, LocalDate agreementDate, LocalDate firstDueDate, int installmentCount,
            Instant createdAt, AgreementLifecycleStatus lifecycleStatus, Instant activatedAt,
            Instant closedAt, Instant cancelledAt, CancellationReason cancellationReason,
            List<Installment> installments) {
        Agreement agreement = new Agreement(id, agreementNumber, customerId, totalAmount,
                agreementDate, firstDueDate, installmentCount, createdAt);
        agreement.lifecycleStatus = Objects.requireNonNull(lifecycleStatus, "lifecycleStatus must not be null");
        agreement.activatedAt = activatedAt;
        agreement.closedAt = closedAt;
        agreement.cancelledAt = cancelledAt;
        agreement.cancellationReason = cancellationReason;
        agreement.installments.addAll(List.copyOf(installments));
        if (!agreement.installments.isEmpty() || lifecycleStatus != AgreementLifecycleStatus.DRAFT) {
            agreement.validateInstallmentPlan();
        }
        return agreement;
    }

    public void generateInstallmentSchedule() {
        requireLifecycle(AgreementLifecycleStatus.DRAFT, "INSTALLMENT_SCHEDULE_REQUIRES_DRAFT");
        if (!installments.isEmpty()) {
            throw new DomainException("INSTALLMENT_PLAN_ALREADY_EXISTS",
                    "Installment schedule has already been generated");
        }

        Money baseAmount = new Money(totalAmount.amount().divide(BigDecimal.valueOf(installmentCount),
                Money.SCALE, RoundingMode.DOWN), totalAmount.currency());
        Money allocated = Money.zero(totalAmount.currency());

        for (int index = 0; index < installmentCount; index++) {
            boolean last = index == installmentCount - 1;
            Money amount = last ? totalAmount.subtract(allocated) : baseAmount;
            installments.add(new Installment(InstallmentId.random(), index + 1,
                    firstDueDate.plusMonths(index), amount));
            allocated = allocated.add(amount);
        }
        validateInstallmentPlan();
    }

    public void activate(Instant activatedAt) {
        requireLifecycle(AgreementLifecycleStatus.DRAFT, "AGREEMENT_ACTIVATION_REQUIRES_DRAFT");
        validateInstallmentPlan();
        this.activatedAt = Objects.requireNonNull(activatedAt, "activatedAt must not be null");
        this.lifecycleStatus = AgreementLifecycleStatus.ACTIVE;
    }

    public void cancel(CancellationReason reason, Instant cancelledAt) {
        requireLifecycle(AgreementLifecycleStatus.DRAFT, "AGREEMENT_CANCELLATION_REQUIRES_DRAFT");
        this.cancellationReason = Objects.requireNonNull(reason, "reason must not be null");
        this.cancelledAt = Objects.requireNonNull(cancelledAt, "cancelledAt must not be null");
        this.lifecycleStatus = AgreementLifecycleStatus.CANCELLED;
    }

    public AllocationPlan allocatePayment(Money paymentAmount, Instant recordedAt) {
        requireLifecycle(AgreementLifecycleStatus.ACTIVE, "AGREEMENT_DOES_NOT_ACCEPT_PAYMENT");
        Objects.requireNonNull(paymentAmount, "paymentAmount must not be null");
        Objects.requireNonNull(recordedAt, "recordedAt must not be null");
        if (!paymentAmount.isPositive()) {
            throw new DomainException("INVALID_PAYMENT_AMOUNT", "Payment amount must be positive");
        }
        if (paymentAmount.isGreaterThan(remainingBalance())) {
            throw new DomainException("PAYMENT_EXCEEDS_REMAINING_BALANCE",
                    "Payment amount exceeds remaining agreement balance");
        }

        Money unallocated = paymentAmount;
        List<AllocationPlan.Entry> entries = new ArrayList<>();
        List<Installment> orderedOpenInstallments = installments.stream()
                .filter(Installment::isOpen)
                .sorted(Comparator.comparing(Installment::dueDate)
                        .thenComparingInt(Installment::sequenceNumber))
                .toList();

        for (Installment installment : orderedOpenInstallments) {
            if (unallocated.isZero()) break;
            Money allocated = installment.allocate(unallocated);
            entries.add(new AllocationPlan.Entry(installment.id(), allocated));
            unallocated = unallocated.subtract(allocated);
        }
        if (!unallocated.isZero()) {
            throw new DomainException("PAYMENT_ALLOCATION_FAILED", "Payment could not be fully allocated");
        }
        if (remainingBalance().isZero()) {
            lifecycleStatus = AgreementLifecycleStatus.CLOSED;
            closedAt = recordedAt;
        }
        return new AllocationPlan(paymentAmount, entries);
    }

    public void reversePayment(List<AllocationPlan.Entry> entries, Instant reversedAt) {
        Objects.requireNonNull(entries, "entries must not be null");
        Objects.requireNonNull(reversedAt, "reversedAt must not be null");
        if (lifecycleStatus != AgreementLifecycleStatus.ACTIVE && lifecycleStatus != AgreementLifecycleStatus.CLOSED) {
            throw new DomainException("AGREEMENT_PAYMENT_REVERSAL_NOT_ALLOWED",
                    "Only a payment on an active or closed agreement can be reversed");
        }
        for (AllocationPlan.Entry entry : entries) {
            Installment installment = installments.stream()
                    .filter(item -> item.id().equals(entry.installmentId()))
                    .findFirst()
                    .orElseThrow(() -> new DomainException("INSTALLMENT_NOT_FOUND",
                            "Installment not found for reversal: " + entry.installmentId().value()));
            installment.deallocate(entry.amount());
        }
        if (lifecycleStatus == AgreementLifecycleStatus.CLOSED && remainingBalance().isPositive()) {
            lifecycleStatus = AgreementLifecycleStatus.ACTIVE;
            closedAt = null;
        }
    }

    public Money remainingBalance() {
        Money remaining = Money.zero(totalAmount.currency());
        for (Installment installment : installments) remaining = remaining.add(installment.remainingAmount());
        return remaining;
    }

    public DelinquencyStatus delinquencyStatus(LocalDate asOfDate) {
        Objects.requireNonNull(asOfDate, "asOfDate must not be null");
        if (lifecycleStatus != AgreementLifecycleStatus.ACTIVE) return DelinquencyStatus.NOT_APPLICABLE;
        return installments.stream().anyMatch(installment -> installment.isOverdue(asOfDate))
                ? DelinquencyStatus.OVERDUE : DelinquencyStatus.CURRENT;
    }

    /**
     * Derived, informational only — not persisted and not part of {@link #remainingBalance()}. See
     * ADR 0008 for why this isn't (yet) a collectible amount.
     */
    public Money accruedPenalty(LocalDate asOfDate, BigDecimal dailyRate) {
        Objects.requireNonNull(asOfDate, "asOfDate must not be null");
        Objects.requireNonNull(dailyRate, "dailyRate must not be null");
        Money penalty = Money.zero(totalAmount.currency());
        for (Installment installment : installments) {
            if (!installment.isOverdue(asOfDate)) continue;
            long daysLate = java.time.temporal.ChronoUnit.DAYS.between(installment.dueDate(), asOfDate);
            BigDecimal factor = dailyRate.multiply(BigDecimal.valueOf(daysLate));
            Money installmentPenalty = new Money(installment.remainingAmount().amount().multiply(factor),
                    totalAmount.currency());
            penalty = penalty.add(installmentPenalty);
        }
        return penalty;
    }

    private void validateInstallmentPlan() {
        if (installments.size() != installmentCount) {
            throw new DomainException("INCOMPLETE_INSTALLMENT_PLAN",
                    "Installment plan must contain exactly " + installmentCount + " installments");
        }
        Money sum = Money.zero(totalAmount.currency());
        for (Installment installment : installments) {
            if (!installment.amount().currency().equals(totalAmount.currency())) {
                throw new DomainException("INSTALLMENT_CURRENCY_MISMATCH",
                        "Every installment must use the agreement currency");
            }
            if (!installment.amount().isPositive()) {
                throw new DomainException("INVALID_INSTALLMENT_AMOUNT", "Every installment amount must be positive");
            }
            sum = sum.add(installment.amount());
        }
        if (sum.compareTo(totalAmount) != 0) {
            throw new DomainException("INSTALLMENT_TOTAL_MISMATCH",
                    "Installment total must equal agreement total");
        }
    }

    private void requireLifecycle(AgreementLifecycleStatus expected, String errorCode) {
        if (lifecycleStatus != expected) {
            throw new DomainException(errorCode,
                    "Expected agreement lifecycle " + expected + " but was " + lifecycleStatus);
        }
    }

    public AgreementId id() { return id; }
    public AgreementNumber agreementNumber() { return agreementNumber; }
    public CustomerId customerId() { return customerId; }
    public Money totalAmount() { return totalAmount; }
    public LocalDate agreementDate() { return agreementDate; }
    public LocalDate firstDueDate() { return firstDueDate; }
    public int installmentCount() { return installmentCount; }
    public List<Installment> installments() { return List.copyOf(installments); }
    public AgreementLifecycleStatus lifecycleStatus() { return lifecycleStatus; }
    public Instant createdAt() { return createdAt; }
    public Instant activatedAt() { return activatedAt; }
    public Instant closedAt() { return closedAt; }
    public Instant cancelledAt() { return cancelledAt; }
    public CancellationReason cancellationReason() { return cancellationReason; }
}
