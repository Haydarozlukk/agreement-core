import { ApiError } from '../lib/api'

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    const violations = error.problem.violations?.map((v) => `${v.field}: ${v.message}`).join('; ')
    return violations ? `${error.message} (${violations})` : error.message
  }
  if (error instanceof Error) return error.message
  return 'Something went wrong'
}

export function ErrorBanner({ error }: { error: unknown }) {
  if (!error) return null
  return (
    <div className="mb-4 rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">
      {errorMessage(error)}
    </div>
  )
}
