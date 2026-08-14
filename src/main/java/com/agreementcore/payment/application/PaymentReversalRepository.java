package com.agreementcore.payment.application;

import com.agreementcore.payment.domain.PaymentId;
import com.agreementcore.payment.domain.PaymentReversal;

public interface PaymentReversalRepository {
    PaymentReversal save(PaymentReversal reversal);
    boolean existsByPaymentId(PaymentId paymentId);
}
