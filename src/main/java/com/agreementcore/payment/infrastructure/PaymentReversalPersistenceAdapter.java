package com.agreementcore.payment.infrastructure;

import com.agreementcore.payment.application.PaymentReversalRepository;
import com.agreementcore.payment.domain.PaymentId;
import com.agreementcore.payment.domain.PaymentReversal;
import com.agreementcore.payment.domain.PaymentReversalId;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentReversalPersistenceAdapter implements PaymentReversalRepository {
    private final SpringDataPaymentReversalRepository repository;

    public PaymentReversalPersistenceAdapter(SpringDataPaymentReversalRepository repository) {
        this.repository = repository;
    }

    @Override
    public PaymentReversal save(PaymentReversal reversal) {
        PaymentReversalJpaEntity entity = new PaymentReversalJpaEntity();
        entity.id = reversal.id().value();
        entity.paymentId = reversal.paymentId().value();
        entity.reason = reversal.reason();
        entity.reversedAt = reversal.reversedAt();
        repository.save(entity);
        return reversal;
    }

    @Override
    public boolean existsByPaymentId(PaymentId paymentId) {
        return repository.existsByPaymentId(paymentId.value());
    }
}
