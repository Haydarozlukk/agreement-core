package com.agreementcore.payment.application;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.payment.domain.ExternalPaymentReference;
import com.agreementcore.payment.domain.Payment;
import com.agreementcore.payment.domain.PaymentId;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository {
    Payment save(Payment payment);
    Optional<Payment> findById(PaymentId id);
    boolean existsByExternalPaymentReference(ExternalPaymentReference reference);
    List<Payment> findByAgreementId(AgreementId agreementId, int page, int size);
    long countByAgreementId(AgreementId agreementId);
}
