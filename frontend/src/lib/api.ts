import type {
  Agreement,
  Customer,
  LedgerEntry,
  LoginResponse,
  Page,
  Payment,
  ProblemDetail,
  StaffUser,
} from './types'

const TOKEN_STORAGE_KEY = 'agreement-core.token'

export class ApiError extends Error {
  status: number
  problem: ProblemDetail

  constructor(status: number, problem: ProblemDetail) {
    super(problem.detail ?? problem.title ?? `Request failed with status ${status}`)
    this.status = status
    this.problem = problem
  }
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_STORAGE_KEY)
}

export function setToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_STORAGE_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
  }
}

let unauthorizedHandler: (() => void) | null = null

export function onUnauthorized(handler: () => void): void {
  unauthorizedHandler = handler
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken()
  const headers = new Headers(options.headers)
  headers.set('Accept', 'application/json')
  if (options.body) {
    headers.set('Content-Type', 'application/json')
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(path, { ...options, headers })

  if (response.status === 401) {
    setToken(null)
    unauthorizedHandler?.()
  }

  if (!response.ok) {
    let problem: ProblemDetail = {}
    try {
      problem = await response.json()
    } catch {
      // response had no JSON body
    }
    throw new ApiError(response.status, problem)
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

export const api = {
  login: (username: string, password: string) =>
    request<LoginResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }),

  listCustomers: (query: string, page: number, size = 20) =>
    request<Page<Customer>>(
      `/api/customers?${new URLSearchParams({ query, page: String(page), size: String(size) })}`,
    ),
  getCustomer: (id: string) => request<Customer>(`/api/customers/${id}`),
  createCustomer: (input: { customerNumber: string; name: string; email: string }) =>
    request<Customer>('/api/customers', { method: 'POST', body: JSON.stringify(input) }),

  listAgreements: (page: number, size = 20) =>
    request<Page<Agreement>>(`/api/agreements?${new URLSearchParams({ page: String(page), size: String(size) })}`),
  listAgreementsByCustomer: (customerId: string) =>
    request<Agreement[]>(`/api/customers/${customerId}/agreements`),
  getAgreement: (id: string) => request<Agreement>(`/api/agreements/${id}`),
  createAgreement: (input: {
    agreementNumber: string
    customerId: string
    totalAmount: string
    currency: string
    agreementDate: string
    firstDueDate: string
    installmentCount: number
  }) => request<Agreement>('/api/agreements', { method: 'POST', body: JSON.stringify(input) }),
  generateSchedule: (id: string) =>
    request<Agreement>(`/api/agreements/${id}/installment-schedule`, { method: 'POST' }),
  activateAgreement: (id: string) => request<Agreement>(`/api/agreements/${id}/activate`, { method: 'POST' }),
  cancelAgreement: (id: string, reason: string) =>
    request<Agreement>(`/api/agreements/${id}/cancel`, { method: 'POST', body: JSON.stringify({ reason }) }),

  listPayments: (agreementId: string, page: number, size = 20) =>
    request<Page<Payment>>(
      `/api/agreements/${agreementId}/payments?${new URLSearchParams({ page: String(page), size: String(size) })}`,
    ),
  recordPayment: (
    agreementId: string,
    input: { externalPaymentReference: string; amount: string; currency: string; paymentDate: string },
  ) =>
    request<Payment>(`/api/agreements/${agreementId}/payments`, {
      method: 'POST',
      body: JSON.stringify(input),
    }),

  listLedger: (agreementId: string, page: number, size = 20) =>
    request<Page<LedgerEntry>>(
      `/api/agreements/${agreementId}/ledger?${new URLSearchParams({ page: String(page), size: String(size) })}`,
    ),

  reversePayment: (agreementId: string, paymentId: string, reason: string) =>
    request<{ id: string; paymentId: string; reason: string; reversedAt: string }>(
      `/api/agreements/${agreementId}/payments/${paymentId}/reversals`,
      { method: 'POST', body: JSON.stringify({ reason }) },
    ),

  createCheckoutSession: (agreementId: string, input: { amount: string; currency: string }) =>
    request<{ sessionId: string; checkoutUrl: string }>(
      `/api/agreements/${agreementId}/payments/checkout-sessions`,
      { method: 'POST', body: JSON.stringify(input) },
    ),

  listUsers: () => request<StaffUser[]>('/api/users'),
  createUser: (input: { username: string; password: string; role: 'ADMIN' | 'OPERATOR' }) =>
    request<StaffUser>('/api/users', { method: 'POST', body: JSON.stringify(input) }),
}
