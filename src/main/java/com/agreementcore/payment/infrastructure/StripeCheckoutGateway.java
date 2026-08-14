package com.agreementcore.payment.infrastructure;

import com.agreementcore.agreement.domain.AgreementId;
import com.agreementcore.payment.application.CheckoutGateway;
import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.shared.domain.Money;
import com.agreementcore.shared.infrastructure.StripeProperties;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.stereotype.Component;

@Component
public class StripeCheckoutGateway implements CheckoutGateway {
    private final StripeProperties properties;

    public StripeCheckoutGateway(StripeProperties properties) {
        this.properties = properties;
    }

    @Override
    public CheckoutSession createSession(AgreementId agreementId, Money amount) {
        if (!properties.configured()) {
            throw new ApplicationException("STRIPE_NOT_CONFIGURED",
                    "STRIPE_SECRET_KEY is not set; Stripe checkout is unavailable in this environment");
        }
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(properties.successUrl() + "?checkout=success")
                .setCancelUrl(properties.cancelUrl() + "?checkout=cancelled")
                .putMetadata("agreementId", agreementId.value().toString())
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(amount.currency().getCurrencyCode().toLowerCase())
                                .setUnitAmount(amount.amount().movePointRight(Money.SCALE).longValueExact())
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("Agreement Core installment payment")
                                        .build())
                                .build())
                        .build())
                .build();
        try {
            RequestOptions options = RequestOptions.builder().setApiKey(properties.secretKey()).build();
            Session session = Session.create(params, options);
            return new CheckoutSession(session.getId(), session.getUrl());
        } catch (StripeException e) {
            throw new ApplicationException("STRIPE_CHECKOUT_FAILED",
                    "Could not create a Stripe checkout session: " + e.getMessage());
        }
    }
}
