package com.agreementcore.payment.api;

import com.agreementcore.payment.application.PaymentApplicationService;
import com.agreementcore.payment.application.RecordPaymentCommand;
import com.agreementcore.shared.infrastructure.StripeProperties;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.net.Webhook;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exercises the one part of the Stripe integration that's verifiable without a real Stripe
 * account: signature verification, using stripe-java's own {@code Webhook.Util} test-signing
 * helper rather than a live secret. Checkout-session creation is a real network call to Stripe
 * and is out of scope here — see docs/stripe-sandbox.md.
 */
class StripeWebhookControllerTest {
    private static final String SECRET = "whsec_test_secret";

    @Test
    void constructEventAcceptsACorrectlySignedPayload() {
        String payload = "{\"id\":\"evt_test\",\"object\":\"event\",\"type\":\"payment_intent.created\"}";
        String header = signedHeader(payload, SECRET);

        assertThatCode(() -> Webhook.constructEvent(payload, header, SECRET))
                .as("a payload signed with the same secret must be accepted")
                .doesNotThrowAnyException();
    }

    @Test
    void constructEventRejectsATamperedPayload() {
        String payload = "{\"id\":\"evt_test\",\"object\":\"event\",\"type\":\"payment_intent.created\"}";
        String header = signedHeader(payload, SECRET);
        String tamperedPayload = payload.replace("payment_intent.created", "checkout.session.completed");

        assertThatThrownBy(() -> Webhook.constructEvent(tamperedPayload, header, SECRET))
                .isInstanceOf(SignatureVerificationException.class);
    }

    @Test
    void constructEventRejectsTheWrongSecret() {
        String payload = "{\"id\":\"evt_test\",\"object\":\"event\",\"type\":\"payment_intent.created\"}";
        String header = signedHeader(payload, "whsec_a_different_secret");

        assertThatThrownBy(() -> Webhook.constructEvent(payload, header, SECRET))
                .isInstanceOf(SignatureVerificationException.class);
    }

    @Test
    void handleRejectsAnInvalidSignatureWithoutTouchingThePaymentService() {
        PaymentApplicationService paymentApplicationService = Mockito.mock(PaymentApplicationService.class);
        StripeProperties properties = new StripeProperties("sk_test", SECRET, "http://x", "http://x");
        StripeWebhookController controller = new StripeWebhookController(paymentApplicationService, properties,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

        ResponseEntity<Void> response = controller.handle(
                "{\"id\":\"evt_test\",\"object\":\"event\",\"type\":\"payment_intent.created\"}",
                "t=1,v1=not-a-real-signature");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(paymentApplicationService, never()).record(any());
    }

    @Test
    void handleIgnoresUnrelatedEventTypes() {
        PaymentApplicationService paymentApplicationService = Mockito.mock(PaymentApplicationService.class);
        StripeProperties properties = new StripeProperties("sk_test", SECRET, "http://x", "http://x");
        StripeWebhookController controller = new StripeWebhookController(paymentApplicationService, properties,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        String payload = "{\"id\":\"evt_test\",\"object\":\"event\",\"type\":\"payment_intent.created\"}";

        ResponseEntity<Void> response = controller.handle(payload, signedHeader(payload, SECRET));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(paymentApplicationService, never()).record(any());
    }

    @Test
    void handleRecordsAPaymentForACompletedCheckoutSession() {
        PaymentApplicationService paymentApplicationService = Mockito.mock(PaymentApplicationService.class);
        StripeProperties properties = new StripeProperties("sk_test", SECRET, "http://x", "http://x");
        StripeWebhookController controller = new StripeWebhookController(paymentApplicationService, properties,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        UUID agreementId = UUID.randomUUID();
        String payload = """
                {
                  "id": "evt_test",
                  "object": "event",
                  "api_version": "2025-05-28.basil",
                  "type": "checkout.session.completed",
                  "data": {
                    "object": {
                      "id": "cs_test_123",
                      "object": "checkout.session",
                      "amount_total": 10050,
                      "currency": "try",
                      "metadata": {"agreementId": "%s"}
                    }
                  }
                }
                """.formatted(agreementId);

        ResponseEntity<Void> response = controller.handle(payload, signedHeader(payload, SECRET));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        ArgumentCaptor<RecordPaymentCommand> captor = ArgumentCaptor.forClass(RecordPaymentCommand.class);
        verify(paymentApplicationService).record(captor.capture());
        assertThat(captor.getValue().agreementId()).isEqualTo(agreementId);
        assertThat(captor.getValue().externalPaymentReference()).isEqualTo("cs_test_123");
        assertThat(captor.getValue().amount()).isEqualByComparingTo("100.50");
        assertThat(captor.getValue().currency()).isEqualTo("TRY");
    }

    private static String signedHeader(String payload, String secret) {
        long timestamp = Webhook.Util.getTimeNow();
        try {
            // computeHmacSha256(key, data) — key first, matching Webhook.Signature's own internal call.
            String signature = Webhook.Util.computeHmacSha256(secret, timestamp + "." + payload);
            return "t=" + timestamp + ",v1=" + signature;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
