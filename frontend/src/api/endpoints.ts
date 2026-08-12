import { api } from './client'
import type { AuthResponse, DashboardStats, Payment, PageResponse, PublicPayment, User, Merchant, AdminStats } from '../types'

export const authApi = {
  register: (payload: { name: string; email: string; mobile: string; password: string; businessName: string }) =>
    api.post<AuthResponse>('/auth/register', payload).then((r) => r.data),
  login: (payload: { email: string; password: string }) =>
    api.post<AuthResponse>('/auth/login', payload).then((r) => r.data),
  me: () => api.get<User>('/auth/me').then((r) => r.data),
}

export interface TransactionQuery {
  status?: string
  page?: number
  size?: number
  from?: string
  to?: string
  sort?: string
}

export const paymentApi = {
  create: (payload: {
    amount: number
    currency: string
    customerName: string
    customerEmail?: string
    customerMobile?: string
    description?: string
  }) => api.post<Payment>('/payments', payload).then((r) => r.data),
  getById: (id: number) => api.get<Payment>(`/payments/${id}`).then((r) => r.data),
  listTransactions: (query: TransactionQuery = {}) =>
    api
      .get<PageResponse<Payment>>('/transactions', {
        params: { ...query, page: query.page ?? 0, size: query.size ?? 10 },
      })
      .then((r) => r.data),
  getTransaction: (id: number) => api.get<Payment>(`/transactions/${id}`).then((r) => r.data),
  dashboard: () => api.get<DashboardStats>('/dashboard').then((r) => r.data),
}

export const publicPaymentApi = {
  get: (reference: string) => api.get<PublicPayment>(`/public/payments/${reference}`).then((r) => r.data),
  initiate: (reference: string) => api.post<Payment>(`/public/payments/${reference}/initiate`).then((r) => r.data),
  simulate: (reference: string, outcome: 'SUCCESS' | 'FAILURE', paymentMethod?: string) =>
    api
      .post<Payment>(`/public/payments/${reference}/simulate`, { outcome, paymentMethod })
      .then((r) => r.data),
}

export const adminApi = {
  merchants: (page = 0, size = 10) =>
    api.get<PageResponse<Merchant>>('/admin/merchants', { params: { page, size } }).then((r) => r.data),
  transactions: (query: TransactionQuery = {}) =>
    api
      .get<PageResponse<Payment>>('/admin/transactions', {
        params: { ...query, page: query.page ?? 0, size: query.size ?? 10 },
      })
      .then((r) => r.data),
  stats: () => api.get<AdminStats>('/admin/stats').then((r) => r.data),
}
