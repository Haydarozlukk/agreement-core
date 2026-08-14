import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../lib/api'
import type { Agreement, LedgerEntry, Payment } from '../lib/types'
import { StatusBadge } from '../components/StatusBadge'
import { ErrorBanner, errorMessage } from '../components/ErrorBanner'

export function AgreementDetailPage() {
  const { agreementId } = useParams<{ agreementId: string }>()
  const [searchParams, setSearchParams] = useSearchParams()
  const [agreement, setAgreement] = useState<Agreement | null>(null)
  const [payments, setPayments] = useState<Payment[]>([])
  const [ledger, setLedger] = useState<LedgerEntry[]>([])
  const [error, setError] = useState<unknown>(null)
  const [actionError, setActionError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)
  const [confirmingCheckout, setConfirmingCheckout] = useState(false)

  function reload() {
    if (!agreementId) return
    Promise.all([
      api.getAgreement(agreementId),
      api.listPayments(agreementId, 0, 50),
      api.listLedger(agreementId, 0, 50),
    ])
      .then(([agreementResult, paymentsResult, ledgerResult]) => {
        setAgreement(agreementResult)
        setPayments(paymentsResult.content)
        setLedger(ledgerResult.content)
        setError(null)
      })
      .catch(setError)
  }

  useEffect(reload, [agreementId])

  // Stripe redirects back here after checkout; the webhook that actually records the payment
  // arrives asynchronously, so poll a few times instead of assuming it's already landed.
  const polledForCheckout = useRef(false)
  useEffect(() => {
    if (searchParams.get('checkout') !== 'success' || polledForCheckout.current) return
    polledForCheckout.current = true
    setConfirmingCheckout(true)
    setSearchParams((params) => {
      params.delete('checkout')
      return params
    }, { replace: true })

    let attempts = 0
    const interval = setInterval(() => {
      attempts += 1
      reload()
      if (attempts >= 5) {
        clearInterval(interval)
        setConfirmingCheckout(false)
      }
    }, 2000)
    return () => clearInterval(interval)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchParams])

  async function runAction(action: () => Promise<unknown>) {
    setBusy(true)
    setActionError(null)
    try {
      await action()
      reload()
    } catch (err) {
      setActionError(err)
    } finally {
      setBusy(false)
    }
  }

  if (error) return <ErrorBanner error={error} />
  if (!agreement || !agreementId) return <p className="text-slate-500">Loading…</p>

  const hasSchedule = agreement.installments.length > 0
  const hasPenalty = Number(agreement.accruedPenalty) > 0

  return (
    <div>
      <Link to="/agreements" className="mb-3 inline-block text-sm text-slate-500 hover:underline">
        ← Back to agreements
      </Link>

      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">{agreement.agreementNumber}</h1>
          <p className="text-sm text-slate-500">
            {agreement.totalAmount} {agreement.currency} · remaining {agreement.remainingBalance}{' '}
            {agreement.currency}
            {hasPenalty && (
              <span className="text-red-600">
                {' '}
                · accrued penalty {agreement.accruedPenalty} {agreement.currency}
              </span>
            )}
          </p>
        </div>
        <div className="flex gap-2">
          <StatusBadge status={agreement.lifecycleStatus} />
          <StatusBadge status={agreement.delinquencyStatus} />
        </div>
      </div>

      {confirmingCheckout && (
        <div className="mb-4 rounded-md border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-800">
          Confirming payment with Stripe — this refreshes automatically once the webhook lands.
        </div>
      )}

      <ErrorBanner error={actionError} />

      {agreement.lifecycleStatus === 'DRAFT' && (
        <div className="mb-6 flex flex-wrap gap-2">
          {!hasSchedule && (
            <button
              disabled={busy}
              onClick={() => runAction(() => api.generateSchedule(agreementId))}
              className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
            >
              Generate schedule
            </button>
          )}
          {hasSchedule && (
            <button
              disabled={busy}
              onClick={() => runAction(() => api.activateAgreement(agreementId))}
              className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
            >
              Activate
            </button>
          )}
          <button
            disabled={busy}
            onClick={() => {
              const reason = window.prompt('Cancellation reason?')
              if (reason) runAction(() => api.cancelAgreement(agreementId, reason))
            }}
            className="rounded-md border border-red-300 px-3 py-1.5 text-sm font-medium text-red-700 hover:bg-red-50 disabled:opacity-50"
          >
            Cancel agreement
          </button>
        </div>
      )}

      {agreement.cancellationReason && (
        <p className="mb-4 text-sm text-slate-500">Cancelled: {agreement.cancellationReason}</p>
      )}

      <h2 className="mb-2 text-lg font-medium text-slate-900">Installments</h2>
      <div className="mb-6 overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">#</th>
              <th className="px-4 py-2">Due date</th>
              <th className="px-4 py-2">Amount</th>
              <th className="px-4 py-2">Paid</th>
              <th className="px-4 py-2">Remaining</th>
              <th className="px-4 py-2">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {agreement.installments.map((installment) => (
              <tr key={installment.id}>
                <td className="px-4 py-2 text-slate-600">{installment.sequenceNumber}</td>
                <td className="px-4 py-2 text-slate-600">{installment.dueDate}</td>
                <td className="px-4 py-2 text-slate-600">{installment.amount}</td>
                <td className="px-4 py-2 text-slate-600">{installment.paidAmount}</td>
                <td className="px-4 py-2 text-slate-600">{installment.remainingAmount}</td>
                <td className="px-4 py-2">
                  <StatusBadge status={installment.status} />
                </td>
              </tr>
            ))}
            {agreement.installments.length === 0 && (
              <tr>
                <td colSpan={6} className="px-4 py-6 text-center text-slate-400">
                  No schedule generated yet.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {agreement.lifecycleStatus === 'ACTIVE' && (
        <>
          <RecordPaymentForm agreementId={agreementId} currency={agreement.currency} onRecorded={reload} />
          <StripeCheckoutButton agreementId={agreementId} currency={agreement.currency} />
        </>
      )}

      <h2 className="mb-2 text-lg font-medium text-slate-900">Payment history</h2>
      <div className="mb-6 overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">Reference</th>
              <th className="px-4 py-2">Amount</th>
              <th className="px-4 py-2">Payment date</th>
              <th className="px-4 py-2">Recorded at</th>
              <th className="px-4 py-2">Allocations</th>
              <th className="px-4 py-2"></th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {payments.map((payment) => (
              <tr key={payment.id}>
                <td className="px-4 py-2 text-slate-600">{payment.externalPaymentReference}</td>
                <td className="px-4 py-2 text-slate-600">
                  {payment.amount} {payment.currency}
                </td>
                <td className="px-4 py-2 text-slate-600">{payment.paymentDate}</td>
                <td className="px-4 py-2 text-slate-600">{new Date(payment.recordedAt).toLocaleString()}</td>
                <td className="px-4 py-2 text-slate-600">{payment.allocations.length} installment(s)</td>
                <td className="px-4 py-2 text-right">
                  <button
                    disabled={busy}
                    onClick={() => {
                      const reason = window.prompt('Reversal reason (e.g. bounced check)?')
                      if (reason) {
                        runAction(() => api.reversePayment(agreementId, payment.id, reason))
                      }
                    }}
                    className="text-xs font-medium text-red-600 hover:underline disabled:opacity-50"
                  >
                    Reverse
                  </button>
                </td>
              </tr>
            ))}
            {payments.length === 0 && (
              <tr>
                <td colSpan={6} className="px-4 py-6 text-center text-slate-400">
                  No payments recorded yet.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      <h2 className="mb-2 text-lg font-medium text-slate-900">Ledger</h2>
      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">Posted</th>
              <th className="px-4 py-2">Account</th>
              <th className="px-4 py-2">Direction</th>
              <th className="px-4 py-2">Amount</th>
              <th className="px-4 py-2">Reference</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {ledger.map((entry) => (
              <tr key={entry.id}>
                <td className="px-4 py-2 text-slate-600">{new Date(entry.postedAt).toLocaleString()}</td>
                <td className="px-4 py-2 text-slate-600">{entry.account}</td>
                <td className="px-4 py-2">
                  <StatusBadge status={entry.direction} />
                </td>
                <td className="px-4 py-2 text-slate-600">
                  {entry.amount} {entry.currency}
                </td>
                <td className="px-4 py-2 text-slate-600">{entry.referenceType.replaceAll('_', ' ')}</td>
              </tr>
            ))}
            {ledger.length === 0 && (
              <tr>
                <td colSpan={5} className="px-4 py-6 text-center text-slate-400">
                  No ledger entries yet — entries post once the agreement is activated.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}

function RecordPaymentForm({
  agreementId,
  currency,
  onRecorded,
}: {
  agreementId: string
  currency: string
  onRecorded: () => void
}) {
  const [externalPaymentReference, setExternalPaymentReference] = useState('')
  const [amount, setAmount] = useState('')
  const [paymentDate, setPaymentDate] = useState(() => new Date().toISOString().slice(0, 10))
  const [error, setError] = useState<unknown>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await api.recordPayment(agreementId, { externalPaymentReference, amount, currency, paymentDate })
      setExternalPaymentReference('')
      setAmount('')
      onRecorded()
    } catch (err) {
      setError(err)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="mb-4 grid grid-cols-1 gap-3 rounded-lg border border-slate-200 bg-white p-4 sm:grid-cols-4"
    >
      <input
        required
        placeholder="External payment reference"
        value={externalPaymentReference}
        onChange={(e) => setExternalPaymentReference(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <input
        required
        type="number"
        step="0.01"
        min="0.01"
        placeholder={`Amount (${currency})`}
        value={amount}
        onChange={(e) => setAmount(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <input
        required
        type="date"
        value={paymentDate}
        onChange={(e) => setPaymentDate(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-3 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
      >
        {submitting ? 'Recording…' : 'Record payment'}
      </button>
      {error !== null && <p className="text-sm text-red-600 sm:col-span-4">{errorMessage(error)}</p>}
    </form>
  )
}

function StripeCheckoutButton({ agreementId, currency }: { agreementId: string; currency: string }) {
  const [amount, setAmount] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleClick() {
    setSubmitting(true)
    setError(null)
    try {
      const session = await api.createCheckoutSession(agreementId, { amount, currency })
      window.location.href = session.checkoutUrl
    } catch (err) {
      setError(err)
      setSubmitting(false)
    }
  }

  return (
    <div className="mb-6 rounded-lg border border-slate-200 bg-white p-4">
      <p className="mb-2 text-sm font-medium text-slate-700">Pay with Stripe (sandbox)</p>
      <div className="flex flex-wrap gap-3">
        <input
          type="number"
          step="0.01"
          min="0.01"
          placeholder={`Amount (${currency})`}
          value={amount}
          onChange={(e) => setAmount(e.target.value)}
          className="rounded-md border border-slate-300 px-3 py-2 text-sm"
        />
        <button
          disabled={submitting || !amount}
          onClick={handleClick}
          className="rounded-md border border-slate-900 px-3 py-2 text-sm font-medium text-slate-900 hover:bg-slate-100 disabled:opacity-50"
        >
          {submitting ? 'Redirecting…' : 'Pay with Stripe'}
        </button>
      </div>
      <p className="mt-2 text-xs text-slate-400">
        Redirects to a real Stripe Checkout page. Requires STRIPE_SECRET_KEY to be configured on the
        backend — see docs/stripe-sandbox.md.
      </p>
      {error !== null && <p className="mt-2 text-sm text-red-600">{errorMessage(error)}</p>}
    </div>
  )
}
