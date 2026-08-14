import { useEffect, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../lib/api'
import type { Agreement, Customer } from '../lib/types'
import { StatusBadge } from '../components/StatusBadge'
import { ErrorBanner, errorMessage } from '../components/ErrorBanner'

export function CustomerDetailPage() {
  const { customerId } = useParams<{ customerId: string }>()
  const [customer, setCustomer] = useState<Customer | null>(null)
  const [agreements, setAgreements] = useState<Agreement[]>([])
  const [error, setError] = useState<unknown>(null)
  const [showForm, setShowForm] = useState(false)

  function reload() {
    if (!customerId) return
    Promise.all([api.getCustomer(customerId), api.listAgreementsByCustomer(customerId)])
      .then(([customerResult, agreementsResult]) => {
        setCustomer(customerResult)
        setAgreements(agreementsResult)
        setError(null)
      })
      .catch(setError)
  }

  useEffect(reload, [customerId])

  if (error) return <ErrorBanner error={error} />
  if (!customer) return <p className="text-slate-500">Loading…</p>

  return (
    <div>
      <Link to="/customers" className="mb-3 inline-block text-sm text-slate-500 hover:underline">
        ← Back to customers
      </Link>
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">{customer.name}</h1>
          <p className="text-sm text-slate-500">
            {customer.customerNumber} · {customer.email}
          </p>
        </div>
        <StatusBadge status={customer.status} />
      </div>

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-lg font-medium text-slate-900">Agreements</h2>
        <button
          onClick={() => setShowForm((v) => !v)}
          className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800"
        >
          {showForm ? 'Close' : 'New agreement'}
        </button>
      </div>

      {showForm && customerId && (
        <NewAgreementForm
          customerId={customerId}
          onCreated={() => {
            setShowForm(false)
            reload()
          }}
        />
      )}

      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">Agreement #</th>
              <th className="px-4 py-2">Total</th>
              <th className="px-4 py-2">Remaining</th>
              <th className="px-4 py-2">Lifecycle</th>
              <th className="px-4 py-2">Delinquency</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {agreements.map((agreement) => (
              <tr key={agreement.id} className="hover:bg-slate-50">
                <td className="px-4 py-2">
                  <Link to={`/agreements/${agreement.id}`} className="font-medium text-slate-900 hover:underline">
                    {agreement.agreementNumber}
                  </Link>
                </td>
                <td className="px-4 py-2 text-slate-600">
                  {agreement.totalAmount} {agreement.currency}
                </td>
                <td className="px-4 py-2 text-slate-600">
                  {agreement.remainingBalance} {agreement.currency}
                </td>
                <td className="px-4 py-2">
                  <StatusBadge status={agreement.lifecycleStatus} />
                </td>
                <td className="px-4 py-2">
                  <StatusBadge status={agreement.delinquencyStatus} />
                </td>
              </tr>
            ))}
            {agreements.length === 0 && (
              <tr>
                <td colSpan={5} className="px-4 py-6 text-center text-slate-400">
                  No agreements yet.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}

function NewAgreementForm({ customerId, onCreated }: { customerId: string; onCreated: () => void }) {
  const [agreementNumber, setAgreementNumber] = useState('')
  const [totalAmount, setTotalAmount] = useState('')
  const [currency, setCurrency] = useState('TRY')
  const [agreementDate, setAgreementDate] = useState(() => new Date().toISOString().slice(0, 10))
  const [firstDueDate, setFirstDueDate] = useState('')
  const [installmentCount, setInstallmentCount] = useState('12')
  const [error, setError] = useState<unknown>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await api.createAgreement({
        agreementNumber,
        customerId,
        totalAmount,
        currency,
        agreementDate,
        firstDueDate,
        installmentCount: Number(installmentCount),
      })
      onCreated()
    } catch (err) {
      setError(err)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="mb-6 grid grid-cols-1 gap-3 rounded-lg border border-slate-200 bg-white p-4 sm:grid-cols-3">
      <input
        required
        placeholder="Agreement number"
        value={agreementNumber}
        onChange={(e) => setAgreementNumber(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <input
        required
        type="number"
        step="0.01"
        min="0.01"
        placeholder="Total amount"
        value={totalAmount}
        onChange={(e) => setTotalAmount(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <select
        value={currency}
        onChange={(e) => setCurrency(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      >
        <option value="TRY">TRY</option>
        <option value="USD">USD</option>
        <option value="EUR">EUR</option>
      </select>
      <label className="text-xs text-slate-500">
        Agreement date
        <input
          required
          type="date"
          value={agreementDate}
          onChange={(e) => setAgreementDate(e.target.value)}
          className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        />
      </label>
      <label className="text-xs text-slate-500">
        First due date
        <input
          required
          type="date"
          value={firstDueDate}
          onChange={(e) => setFirstDueDate(e.target.value)}
          className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        />
      </label>
      <label className="text-xs text-slate-500">
        Installments
        <input
          required
          type="number"
          min="1"
          max="120"
          value={installmentCount}
          onChange={(e) => setInstallmentCount(e.target.value)}
          className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        />
      </label>
      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-3 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50 sm:col-span-3"
      >
        {submitting ? 'Creating…' : 'Create draft agreement'}
      </button>
      {error !== null && <p className="text-sm text-red-600 sm:col-span-3">{errorMessage(error)}</p>}
    </form>
  )
}
