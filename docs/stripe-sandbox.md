# Stripe sandbox setup

The checkout/webhook integration is fully wired in code but ships unconfigured — `STRIPE_SECRET_KEY`
defaults to blank, and `POST /api/agreements/{id}/payments/checkout-sessions` returns
`STRIPE_NOT_CONFIGURED` (503) until it's set. This is what to do with your own Stripe account to turn
it on and test it locally.

## 1. Get test-mode keys

Create a free Stripe account (or use an existing one) and, from the Dashboard in **test mode**, copy:

- the **Secret key** (`sk_test_...`) → `STRIPE_SECRET_KEY`
- nothing else yet — the webhook secret comes from step 3

## 2. Run the backend with your key

```bash
STRIPE_SECRET_KEY=sk_test_... \
STRIPE_SUCCESS_URL=http://localhost:5173/agreements \
STRIPE_CANCEL_URL=http://localhost:5173/agreements \
  ./mvnw spring-boot:run
```
(alongside the `JWT_SECRET`/`ADMIN_BOOTSTRAP_*` variables described in the main README)

## 3. Forward webhooks locally with the Stripe CLI

Stripe needs a reachable URL to call back; the [Stripe CLI](https://stripe.com/docs/stripe-cli) forwards
events to your machine without exposing anything publicly:

```bash
stripe login
stripe listen --forward-to localhost:8080/api/webhooks/stripe
```

The CLI prints a webhook signing secret (`whsec_...`) — set it as `STRIPE_WEBHOOK_SECRET` and restart
the backend (or export it before starting in step 2).

## 4. Try it

1. Sign in to the frontend, open an `ACTIVE` agreement.
2. Click **Pay with Stripe (sandbox)** and enter an amount.
3. You'll be redirected to a real Stripe-hosted Checkout page. Use a
   [Stripe test card](https://stripe.com/docs/testing) (`4242 4242 4242 4242`, any future expiry, any
   CVC).
4. On success, Stripe redirects back to the frontend and calls the webhook in the background; the
   `stripe listen` terminal shows the event being forwarded and the response status from this app.
   The payment shows up in the agreement's payment history and ledger once the webhook lands — this is
   asynchronous, so it can take a second or two after the redirect.

## API version

This app pins `stripe-java` 29.2.0, whose bundled model classes expect API version
`2025-05-28.basil`. If your Stripe account's default API version is materially newer/older, either
upgrade `stripe-java` to match or pin your webhook endpoint's API version in the Stripe Dashboard to
`2025-05-28.basil` when you create it. A mismatch doesn't silently drop events — the webhook handler
uses `deserializeUnsafe()` specifically so a version mismatch fails loudly (422, logged) instead of
looking like a no-op.

## What's verified without a Stripe account, and what isn't

- Webhook signature verification (`StripeWebhookControllerTest`) is a real unit test against
  `stripe-java`'s own test-signing helper — no account or network call involved.
- Checkout session *creation* (`Session.create(...)`) makes a real call to Stripe's API and cannot be
  exercised without a valid secret key. Treat the checkout-session endpoint as code-reviewed but not
  live-tested until you run it with your own key.
