package com.agreementcore.payment.application;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.payment.domain.ExternalPaymentReference;
import com.agreementcore.payment.domain.Payment;

import java.util.List;

public interface PaymentRepository {
    Payment save(Payment payment);
    boolean existsByExternalPaymentReference(ExternalPaymentReference reference);
    List<Payment> findByAgreementId(AgreementId agreementId, int page, int size);
    long countByAgreementId(AgreementId agreementId);
}
