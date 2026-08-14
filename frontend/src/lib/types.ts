export interface LoginResponse {
  token: string
  username: string
  role: 'ADMIN' | 'OPERATOR'
}

export interface Customer {
  id: string
  customerNumber: string
  name: string
  email: string
  status: 'ACTIVE' | 'INACTIVE'
  createdAt: string
}

export interface Installment {
  id: string
  sequenceNumber: number
  dueDate: string
  amount: string
  paidAmount: string
  remainingAmount: string
  status: 'PENDING' | 'PARTIALLY_PAID' | 'PAID'
}

export interface Agreement {
  id: string
  agreementNumber: string
  customerId: string
  totalAmount: string
  currency: string
  remainingBalance: string
  agreementDate: string
  firstDueDate: string
  installmentCount: number
  lifecycleStatus: 'DRAFT' | 'ACTIVE' | 'CLOSED' | 'CANCELLED'
  delinquencyStatus: 'CURRENT' | 'OVERDUE' | 'NOT_APPLICABLE'
  accruedPenalty: string
  createdAt: string
  activatedAt: string | null
  closedAt: string | null
  cancelledAt: string | null
  cancellationReason: string | null
  installments: Installment[]
}

export interface LedgerEntry {
  id: string
  account: 'RECEIVABLE' | 'CASH' | 'REVENUE'
  direction: 'DEBIT' | 'CREDIT'
  amount: string
  currency: string
  referenceType: 'AGREEMENT_ACTIVATED' | 'PAYMENT' | 'PAYMENT_REVERSAL'
  referenceId: string
  postedAt: string
}

export interface PaymentAllocation {
  id: string
  installmentId: string
  amount: string
}

export interface Payment {
  id: string
  agreementId: string
  externalPaymentReference: string
  amount: string
  currency: string
  paymentDate: string
  recordedAt: string
  allocations: PaymentAllocation[]
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
}

export interface StaffUser {
  id: string
  username: string
  role: 'ADMIN' | 'OPERATOR'
  active: boolean
  createdAt: string
}

export interface ProblemDetail {
  title?: string
  status?: number
  detail?: string
  errorCode?: string
  violations?: { field: string; message: string }[]
}
