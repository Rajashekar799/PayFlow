import axios, { AxiosError } from 'axios'
import type { ApiError } from '../types'

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1'

const TOKEN_KEY = 'payflow_token'

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let onUnauthorized: (() => void) | null = null

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiError>) => {
    if (error.response?.status === 401 && onUnauthorized && !error.config?.url?.includes('/auth/login')) {
      onUnauthorized()
    }
    return Promise.reject(error)
  },
)

export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string | null) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_KEY)
  }
}

export function extractApiError(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data
    if (data && typeof data === 'object' && 'message' in data) {
      const message = (data as ApiError).message
      if ((data as ApiError).fields) {
        const details = Object.entries((data as ApiError).fields!)
          .map(([field, msg]) => `${field}: ${msg}`)
          .join(', ')
        return `${message} ${details}`.trim()
      }
      return message
    }
    if (!error.response) {
      return 'Cannot reach the server. Is the backend running?'
    }
  }
  return 'Something went wrong. Please try again.'
}
