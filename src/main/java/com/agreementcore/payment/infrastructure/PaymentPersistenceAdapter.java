package com.agreementcore.payment.infrastructure;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.agreement.domain.InstallmentId;
import com.agreementcore.payment.application.PaymentRepository;
import com.agreementcore.payment.domain.ExternalPaymentReference;
import com.agreementcore.payment.domain.Payment;
import com.agreementcore.payment.domain.PaymentAllocation;
import com.agreementcore.payment.domain.PaymentAllocationId;
import com.agreementcore.payment.domain.PaymentId;
import com.agreementcore.shared.domain.Money;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Currency;
import java.util.List;
import java.util.Optional;

@Repository
public class PaymentPersistenceAdapter implements PaymentRepository {
    private final SpringDataPaymentRepository repository;

    public PaymentPersistenceAdapter(SpringDataPaymentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Payment save(Payment payment) {
        PaymentJpaEntity entity = new PaymentJpaEntity();
        entity.id = payment.id().value();
        entity.agreementId = payment.agreementId().value();
        entity.externalPaymentReference = payment.externalPaymentReference().value();
        entity.amount = payment.amount().amount();
        entity.currency = payment.amount().currency().getCurrencyCode();
        entity.paymentDate = payment.paymentDate();
        entity.recordedAt = payment.recordedAt();
        for (PaymentAllocation allocation : payment.allocations()) {
            PaymentAllocationJpaEntity child = new PaymentAllocationJpaEntity();
            child.id = allocation.id().value();
            child.payment = entity;
            child.installmentId = allocation.installmentId().value();
            child.amount = allocation.amount().amount();
            entity.allocations.add(child);
        }
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<Payment> findById(PaymentId id) {
        return repository.findById(id.value()).map(this::toDomain);
    }

    @Override
    public boolean existsByExternalPaymentReference(ExternalPaymentReference reference) {
        return repository.existsByExternalPaymentReference(reference.value());
    }

    @Override
    public List<Payment> findByAgreementId(AgreementId agreementId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "recordedAt"));
        return repository.findByAgreementId(agreementId.value(), pageable).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public long countByAgreementId(AgreementId agreementId) {
        return repository.countByAgreementId(agreementId.value());
    }

    private Payment toDomain(PaymentJpaEntity entity) {
        Currency currency = Currency.getInstance(entity.currency);
        List<PaymentAllocation> allocations = entity.allocations.stream()
                .map(item -> new PaymentAllocation(new PaymentAllocationId(item.id),
                        new InstallmentId(item.installmentId), new Money(item.amount, currency)))
                .toList();
        return Payment.restore(new PaymentId(entity.id), new AgreementId(entity.agreementId),
                new ExternalPaymentReference(entity.externalPaymentReference),
                new Money(entity.amount, currency), entity.paymentDate, entity.recordedAt, allocations);
    }
}
