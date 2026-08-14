package com.agreementcore.payment.api;

import com.agreementcore.payment.application.PaymentApplicationService;
import com.agreementcore.payment.application.RecordPaymentCommand;
import com.agreementcore.shared.application.ApplicationException;
import com.agreementcore.shared.infrastructure.StripeProperties;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Stripe calls this directly — no JWT, no session. Authenticity comes from the signature check
 * instead (see {@code SecurityConfiguration}, which permits this one path unauthenticated).
 */
@RestController
@RequestMapping("/api/webhooks")
public class StripeWebhookController {
    private static final Logger log = LoggerFactory.getLogger(StripeWebhookController.class);

    private final PaymentApplicationService paymentApplicationService;
    private final StripeProperties stripeProperties;
    private final Clock clock;

    public StripeWebhookController(PaymentApplicationService paymentApplicationService,
            StripeProperties stripeProperties, Clock clock) {
        this.paymentApplicationService = paymentApplicationService;
        this.stripeProperties = stripeProperties;
        this.clock = clock;
    }

    @PostMapping("/stripe")
    public ResponseEntity<Void> handle(@RequestBody String payload,
            @RequestHeader("Stripe-Signature") String signature) {
        if (stripeProperties.webhookSecret() == null || stripeProperties.webhookSecret().isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        Event event;
        try {
            event = Webhook.constructEvent(payload, signature, stripeProperties.webhookSecret());
        } catch (SignatureVerificationException e) {
            log.warn("Rejected a Stripe webhook with an invalid signature");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        if (!"checkout.session.completed".equals(event.getType())) {
            return ResponseEntity.ok().build();
        }
        StripeObject stripeObject;
        try {
            // deserializeUnsafe (not getObject/Optional) so an API-version mismatch between this
            // webhook endpoint and the stripe-java version fails loudly instead of silently
            // dropping the payment — see docs/stripe-sandbox.md.
            stripeObject = event.getDataObjectDeserializer().deserializeUnsafe();
        } catch (EventDataObjectDeserializationException e) {
            log.error("Could not deserialize Stripe event {}: {}", event.getId(), e.getMessage());
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).build();
        }
        if (!(stripeObject instanceof Session session)) {
            return ResponseEntity.ok().build();
        }
        String agreementId = session.getMetadata() == null ? null : session.getMetadata().get("agreementId");
        if (agreementId == null || session.getAmountTotal() == null || session.getCurrency() == null) {
            log.warn("Stripe checkout.session.completed missing agreementId/amount/currency metadata");
            return ResponseEntity.ok().build();
        }

        BigDecimal amount = BigDecimal.valueOf(session.getAmountTotal(), 2);
        try {
            paymentApplicationService.record(new RecordPaymentCommand(UUID.fromString(agreementId), session.getId(),
                    amount, session.getCurrency().toUpperCase(), LocalDate.now(clock)));
        } catch (ApplicationException e) {
            if ("DUPLICATE_PAYMENT_REFERENCE".equals(e.code())) {
                // Stripe redelivers webhooks; this session was already recorded — acknowledge, don't retry.
                return ResponseEntity.ok().build();
            }
            log.error("Failed to record payment for Stripe session {}: {}", session.getId(), e.getMessage());
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).build();
        }
        return ResponseEntity.ok().build();
    }
}
