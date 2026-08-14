import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../lib/api'
import type { Agreement } from '../lib/types'
import { StatusBadge } from '../components/StatusBadge'
import { ErrorBanner } from '../components/ErrorBanner'

const PAGE_SIZE = 20

export function AgreementsPage() {
  const [agreements, setAgreements] = useState<Agreement[]>([])
  const [page, setPage] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    api
      .listAgreements(page, PAGE_SIZE)
      .then((result) => {
        if (cancelled) return
        setAgreements(result.content)
        setTotalElements(result.totalElements)
        setError(null)
      })
      .catch((err) => !cancelled && setError(err))
      .finally(() => !cancelled && setLoading(false))
    return () => {
      cancelled = true
    }
  }, [page])

  const totalPages = Math.max(1, Math.ceil(totalElements / PAGE_SIZE))

  return (
    <div>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold text-slate-900">Agreements</h1>
        <span className="text-sm text-slate-500">{totalElements} total</span>
      </div>
      <ErrorBanner error={error} />
      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">Agreement #</th>
              <th className="px-4 py-2">Total</th>
              <th className="px-4 py-2">Remaining</th>
              <th className="px-4 py-2">Lifecycle</th>
              <th className="px-4 py-2">Delinquency</th>
              <th className="px-4 py-2">First due</th>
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
                <td className="px-4 py-2 text-slate-600">{agreement.firstDueDate}</td>
              </tr>
            ))}
            {!loading && agreements.length === 0 && (
              <tr>
                <td colSpan={6} className="px-4 py-6 text-center text-slate-400">
                  No agreements yet.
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
