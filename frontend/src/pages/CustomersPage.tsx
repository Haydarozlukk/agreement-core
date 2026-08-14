import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../lib/api'
import type { Customer } from '../lib/types'
import { StatusBadge } from '../components/StatusBadge'
import { ErrorBanner, errorMessage } from '../components/ErrorBanner'

const PAGE_SIZE = 20

export function CustomersPage() {
  const [customers, setCustomers] = useState<Customer[]>([])
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [error, setError] = useState<unknown>(null)
  const [showForm, setShowForm] = useState(false)

  function reload() {
    api
      .listCustomers(query, page, PAGE_SIZE)
      .then((result) => {
        setCustomers(result.content)
        setTotalElements(result.totalElements)
        setError(null)
      })
      .catch(setError)
  }

  useEffect(reload, [query, page])

  const totalPages = Math.max(1, Math.ceil(totalElements / PAGE_SIZE))

  return (
    <div>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold text-slate-900">Customers</h1>
        <button
          onClick={() => setShowForm((v) => !v)}
          className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800"
        >
          {showForm ? 'Close' : 'New customer'}
        </button>
      </div>

      {showForm && (
        <NewCustomerForm
          onCreated={() => {
            setShowForm(false)
            reload()
          }}
        />
      )}

      <ErrorBanner error={error} />

      <input
        value={query}
        onChange={(e) => {
          setPage(0)
          setQuery(e.target.value)
        }}
        placeholder="Search by number, name, or email…"
        className="mb-3 w-full max-w-md rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-slate-500 focus:outline-none"
      />

      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">Customer #</th>
              <th className="px-4 py-2">Name</th>
              <th className="px-4 py-2">Email</th>
              <th className="px-4 py-2">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {customers.map((customer) => (
              <tr key={customer.id} className="hover:bg-slate-50">
                <td className="px-4 py-2">
                  <Link to={`/customers/${customer.id}`} className="font-medium text-slate-900 hover:underline">
                    {customer.customerNumber}
                  </Link>
                </td>
                <td className="px-4 py-2 text-slate-600">{customer.name}</td>
                <td className="px-4 py-2 text-slate-600">{customer.email}</td>
                <td className="px-4 py-2">
                  <StatusBadge status={customer.status} />
                </td>
              </tr>
            ))}
            {customers.length === 0 && (
              <tr>
                <td colSpan={4} className="px-4 py-6 text-center text-slate-400">
                  No customers found.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
      <div className="mt-3 flex items-center justify-end gap-2 text-sm">
        <button
          disabled={page === 0}
          onClick={() => setPage((p) => Math.max(0, p - 1))}
          className="rounded-md border border-slate-300 px-3 py-1 disabled:opacity-40"
        >
          Previous
        </button>
        <span className="text-slate-500">
          Page {page + 1} of {totalPages}
        </span>
        <button
          disabled={page + 1 >= totalPages}
          onClick={() => setPage((p) => p + 1)}
          className="rounded-md border border-slate-300 px-3 py-1 disabled:opacity-40"
        >
          Next
        </button>
      </div>
    </div>
  )
}

function NewCustomerForm({ onCreated }: { onCreated: () => void }) {
  const [customerNumber, setCustomerNumber] = useState('')
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await api.createCustomer({ customerNumber, name, email })
      onCreated()
    } catch (err) {
      setError(err)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="mb-4 grid grid-cols-1 gap-3 rounded-lg border border-slate-200 bg-white p-4 sm:grid-cols-4">
      <input
        required
        placeholder="Customer number"
        value={customerNumber}
        onChange={(e) => setCustomerNumber(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <input
        required
        placeholder="Name"
        value={name}
        onChange={(e) => setName(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <input
        required
        type="email"
        placeholder="Email"
        value={email}
        onChange={(e) => setEmail(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-3 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
      >
        {submitting ? 'Creating…' : 'Create'}
      </button>
      {error !== null && <p className="col-span-full text-sm text-red-600">{errorMessage(error)}</p>}
    </form>
  )
}
