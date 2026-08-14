package com.agreementcore.payment.application;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.shared.domain.Money;

/** Port for creating a hosted checkout session with a real payment provider (Stripe, in sandbox mode). */
public interface CheckoutGateway {
    CheckoutSession createSession(AgreementId agreementId, Money amount);

    record CheckoutSession(String providerSessionId, String checkoutUrl) {
    }
}
