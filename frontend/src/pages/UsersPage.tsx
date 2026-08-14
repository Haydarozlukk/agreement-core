import { useEffect, useState, type FormEvent } from 'react'
import { api } from '../lib/api'
import type { StaffUser } from '../lib/types'
import { StatusBadge } from '../components/StatusBadge'
import { ErrorBanner, errorMessage } from '../components/ErrorBanner'

export function UsersPage() {
  const [users, setUsers] = useState<StaffUser[]>([])
  const [error, setError] = useState<unknown>(null)
  const [showForm, setShowForm] = useState(false)

  function reload() {
    api
      .listUsers()
      .then((result) => {
        setUsers(result)
        setError(null)
      })
      .catch(setError)
  }

  useEffect(reload, [])

  return (
    <div>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold text-slate-900">Staff accounts</h1>
        <button
          onClick={() => setShowForm((v) => !v)}
          className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800"
        >
          {showForm ? 'Close' : 'New account'}
        </button>
      </div>

      {showForm && (
        <NewUserForm
          onCreated={() => {
            setShowForm(false)
            reload()
          }}
        />
      )}

      <ErrorBanner error={error} />

      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-2">Username</th>
              <th className="px-4 py-2">Role</th>
              <th className="px-4 py-2">Active</th>
              <th className="px-4 py-2">Created</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {users.map((user) => (
              <tr key={user.id}>
                <td className="px-4 py-2 font-medium text-slate-900">{user.username}</td>
                <td className="px-4 py-2">
                  <StatusBadge status={user.role} />
                </td>
                <td className="px-4 py-2 text-slate-600">{user.active ? 'Yes' : 'No'}</td>
                <td className="px-4 py-2 text-slate-600">{new Date(user.createdAt).toLocaleDateString()}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

function NewUserForm({ onCreated }: { onCreated: () => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState<'ADMIN' | 'OPERATOR'>('OPERATOR')
  const [error, setError] = useState<unknown>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await api.createUser({ username, password, role })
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
        minLength={3}
        placeholder="Username"
        value={username}
        onChange={(e) => setUsername(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <input
        required
        minLength={10}
        type="password"
        placeholder="Password (min 10 chars)"
        value={password}
        onChange={(e) => setPassword(e.target.value)}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      />
      <select
        value={role}
        onChange={(e) => setRole(e.target.value as 'ADMIN' | 'OPERATOR')}
        className="rounded-md border border-slate-300 px-3 py-2 text-sm"
      >
        <option value="OPERATOR">OPERATOR</option>
        <option value="ADMIN">ADMIN</option>
      </select>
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
