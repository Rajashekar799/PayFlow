export type Role = 'MERCHANT' | 'ADMIN'

export type UserStatus = 'ACTIVE' | 'INACTIVE'

export type PaymentStatus = 'CREATED' | 'INITIATED' | 'PENDING' | 'SUCCESS' | 'FAILED'

export type PaymentMethod = 'CARD' | 'UPI' | 'NET_BANKING' | 'WALLET' | 'UNKNOWN'

export interface User {
  id: number
  name: string
  email: string
  mobile: string
  businessName?: string | null
  role: Role
  status: UserStatus
}

export interface AuthResponse {
  accessToken: string
  user: User
}

export interface Payment {
  id: number
  paymentReference: string
  amount: number
  currency: string
  customerName?: string | null
  customerEmail?: string | null
  customerMobile?: string | null
  description?: string | null
  status: PaymentStatus
  gatewayTransactionId?: string | null
  paymentMethod: PaymentMethod
  createdAt: string
  updatedAt: string
  completedAt?: string | null
  paymentUrl: string
}

export interface PublicPayment {
  paymentReference: string
  businessName: string
  amount: number
  currency: string
  description?: string | null
  status: PaymentStatus
}

export interface DashboardStats {
  totalTransactions: number
  successfulPayments: number
  pendingPayments: number
  failedPayments: number
  totalSuccessfulAmount: number
  todayCollections: number
  todaySuccessCount: number
  recentTransactions: Payment[]
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  last: boolean
}

export interface Merchant {
  id: number
  businessName: string
  name: string
  email: string
  mobile: string
  role: Role
  status: UserStatus
  createdAt: string
}

export interface AdminStats {
  totalMerchants: number
  totalTransactions: number
  successfulPayments: number
  pendingPayments: number
  failedPayments: number
  totalSuccessfulAmount: number
}

export interface ApiError {
  timestamp: string
  status: number
  code: string
  message: string
  path: string
  fields?: Record<string, string>
}
