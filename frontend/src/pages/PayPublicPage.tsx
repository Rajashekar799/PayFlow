import { useCallback, useEffect, useRef, useState } from 'react'
import { useParams } from 'react-router-dom'
import { publicPaymentApi } from '../api/endpoints'
import { extractApiError } from '../api/client'
import { useToast } from '../components/Toast'
import { Modal } from '../components/Overlay'
import { PageLoader, ErrorState } from '../components/Feedback'
import { formatMoney } from '../utils/format'
import type { PaymentMethod, PaymentStatus, PublicPayment } from '../types'

const isFinalStatus = (s: PaymentStatus): s is 'SUCCESS' | 'FAILED' => s === 'SUCCESS' || s === 'FAILED'

const CORRECT_OTP = '123456'
const OTP_TTL_SECONDS = 30

interface MethodOption {
  id: PaymentMethod
  label: string
  hint: string
  monogram: string
  fields: { key: string; placeholder: string; type?: string }[]
}

const METHODS: MethodOption[] = [
  {
    id: 'CARD',
    label: 'Credit / Debit Card',
    hint: 'Visa, Mastercard, RuPay',
    monogram: 'CC',
    fields: [
      { key: 'cardNumber', placeholder: '4242 4242 4242 4242' },
      { key: 'expiry', placeholder: 'MM / YY' },
      { key: 'cvv', placeholder: 'CVV', type: 'password' },
    ],
  },
  {
    id: 'UPI',
    label: 'UPI',
    hint: 'GPay, PhonePe, Paytm',
    monogram: 'UP',
    fields: [{ key: 'upiId', placeholder: 'yourname@bank' }],
  },
  {
    id: 'NET_BANKING',
    label: 'Net Banking',
    hint: 'All major banks',
    monogram: 'NB',
    fields: [{ key: 'bank', placeholder: 'HDFC Bank' }],
  },
  {
    id: 'WALLET',
    label: 'Wallet',
    hint: 'Paytm, Amazon Pay',
    monogram: 'WL',
    fields: [{ key: 'mobile', placeholder: '+91 98765 43210' }],
  },
]

const methodById = (id: PaymentMethod | null): MethodOption | undefined =>
  METHODS.find((m) => m.id === id)

export default function PayPublicPage() {
  const { paymentReference } = useParams<{ paymentReference: string }>()
  const { error: toastError } = useToast()
  const [payment, setPayment] = useState<PublicPayment | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [result, setResult] = useState<'SUCCESS' | 'FAILED' | null>(null)
  const [resultMethod, setResultMethod] = useState<PaymentMethod | null>(null)

  const [simStep, setSimStep] = useState<'method' | 'otp'>('method')
  const [method, setMethod] = useState<PaymentMethod | null>(null)
  const [sendingOtp, setSendingOtp] = useState(false)
  const [otpSent, setOtpSent] = useState(false)
  const [otp, setOtp] = useState('')
  const [secondsLeft, setSecondsLeft] = useState(0)
  const [verifying, setVerifying] = useState(false)
  const sendTimerRef = useRef<number | null>(null)

  const load = useCallback(async () => {
    if (!paymentReference) return
    setLoading(true)
    setLoadError(null)
    try {
      const p = await publicPaymentApi.get(paymentReference)
      setPayment(p)
      if (isFinalStatus(p.status)) {
        setResult(p.status === 'SUCCESS' ? 'SUCCESS' : 'FAILED')
      }
    } catch (err) {
      setLoadError(extractApiError(err))
    } finally {
      setLoading(false)
    }
  }, [paymentReference])

  useEffect(() => {
    void load()
  }, [load])

  useEffect(() => {
    if (secondsLeft <= 0) return
    const id = window.setInterval(() => {
      setSecondsLeft((s) => s - 1)
    }, 1000)
    return () => window.clearInterval(id)
  }, [secondsLeft > 0])

  useEffect(() => {
    return () => {
      if (sendTimerRef.current) window.clearTimeout(sendTimerRef.current)
    }
  }, [])

  const resetModal = () => {
    setSimStep('method')
    setMethod(null)
    setSendingOtp(false)
    setOtpSent(false)
    setOtp('')
    setSecondsLeft(0)
    setVerifying(false)
    setModalOpen(true)
  }

  const handlePayNow = async () => {
    if (!paymentReference) return
    setBusy(true)
    try {
      const updated = await publicPaymentApi.initiate(paymentReference)
      setPayment((prev) => (prev ? { ...prev, status: updated.status } : prev))
      resetModal()
    } catch (err) {
      toastError(extractApiError(err))
    } finally {
      setBusy(false)
    }
  }

  const handleChooseMethod = (id: PaymentMethod) => {
    if (verifying) return
    setMethod(id)
  }

  const handleContinue = () => {
    if (!method) return
    setSimStep('otp')
  }

  const handleBack = () => {
    if (verifying) return
    setSimStep('method')
    setOtpSent(false)
    setOtp('')
    setSecondsLeft(0)
  }

  const handleSendOtp = () => {
    if (sendingOtp) return
    setSendingOtp(true)
    if (sendTimerRef.current) window.clearTimeout(sendTimerRef.current)
    sendTimerRef.current = window.setTimeout(() => {
      setSendingOtp(false)
      setOtpSent(true)
      setSecondsLeft(OTP_TTL_SECONDS)
    }, 900)
  }

  const handleVerify = async () => {
    if (!paymentReference || !method || verifying) return
    setVerifying(true)
    try {
      const success = otp.trim() === CORRECT_OTP
      const updated = await publicPaymentApi.simulate(paymentReference, success ? 'SUCCESS' : 'FAILURE', method)
      setPayment((prev) => (prev ? { ...prev, status: updated.status } : prev))
      setResult(updated.status === 'SUCCESS' ? 'SUCCESS' : 'FAILED')
      setResultMethod(method)
      setModalOpen(false)
    } catch (err) {
      toastError(extractApiError(err))
    } finally {
      setVerifying(false)
    }
  }

  if (loading) {
    return (
      <div className="pay-page">
        <div className="pay-card">
          <PageLoader label="Loading payment…" />
        </div>
      </div>
    )
  }

  if (loadError || !payment) {
    return (
      <div className="pay-page">
        <div className="pay-card">
          <ErrorState message={loadError ?? 'Payment not found'} />
        </div>
      </div>
    )
  }

  const selected = methodById(method)

  return (
    <div className="pay-page">
      <div className="pay-card">
        <div className="pay-brand">
          <span className="auth-brand__logo">P</span>
          <span className="auth-brand__name">PayFlow</span>
        </div>

        <div className="pay-merchant">
          <span className="pay-merchant__avatar">{payment.businessName.charAt(0).toUpperCase()}</span>
          <span className="pay-merchant__name">{payment.businessName}</span>
        </div>

        <div className="pay-amount">
          <span className="pay-amount__currency">{payment.currency}</span>
          <span className="pay-amount__value">{Number(payment.amount).toFixed(2)}</span>
        </div>

        {payment.description && <p className="pay-description">{payment.description}</p>}

        <div className="pay-meta">
          <div>
            <span className="pay-meta__label">Reference</span>
            <span className="mono">{payment.paymentReference}</span>
          </div>
          <div>
            <span className="pay-meta__label">Status</span>
            <span className={`badge badge--${payment.status.toLowerCase()}`}>{payment.status}</span>
          </div>
        </div>

        <div className="pay-actions">
          {result === 'SUCCESS' && (
            <div className="pay-result pay-result--success">
              <div className="success-check" aria-hidden="true">
                ✓
              </div>
              <h2>Payment successful</h2>
              <p>
                You paid {formatMoney(payment.amount, payment.currency)} to {payment.businessName}.
                {resultMethod ? ` Paid via ${methodById(resultMethod)?.label ?? resultMethod}.` : ''}
              </p>
              <button className="btn btn--ghost" onClick={() => void load()}>
                View receipt
              </button>
            </div>
          )}

          {result === 'FAILED' && (
            <div className="pay-result pay-result--failed">
              <div className="fail-check" aria-hidden="true">
                ✕
              </div>
              <h2>Payment failed</h2>
              <p>Your payment could not be completed. No amount was deducted.</p>
              <button className="btn btn--primary" onClick={() => void load()}>
                Try again
              </button>
            </div>
          )}

          {!result && (
            <button className="btn btn--primary btn--block btn--lg" onClick={() => void handlePayNow()} disabled={busy}>
              {busy ? 'Initiating…' : 'Pay Now'}
            </button>
          )}
        </div>

        <p className="pay-secure">
          <span aria-hidden="true">🔒</span> Secured by PayFlow · Simulated payment gateway
        </p>
      </div>

      <Modal
        open={modalOpen}
        onClose={() => {
          if (!verifying) setModalOpen(false)
        }}
        title={simStep === 'method' ? 'Choose payment method' : 'Verify payment'}
        width="sm"
      >
        {simStep === 'method' ? (
          <>
            <p className="modal-copy">
              This is a <strong>simulated</strong> payment. Pick how you want to pay.
            </p>
            <div className="pay-methods">
              {METHODS.map((m) => (
                <button
                  key={m.id}
                  type="button"
                  className={`pay-method${method === m.id ? ' pay-method--selected' : ''}`}
                  onClick={() => handleChooseMethod(m.id)}
                >
                  <span className="pay-method__monogram">{m.monogram}</span>
                  <span className="pay-method__text">
                    <span className="pay-method__label">{m.label}</span>
                    <span className="pay-method__hint">{m.hint}</span>
                  </span>
                  <span className="pay-method__radio" aria-hidden="true" />
                </button>
              ))}
            </div>
            <button
              className="btn btn--primary btn--block"
              onClick={handleContinue}
              disabled={!method || busy}
            >
              Continue
            </button>
          </>
        ) : (
          <>
            {selected && (
              <div className="otp-method">
                <span className="otp-method__monogram">{selected.monogram}</span>
                <div className="otp-method__text">
                  <span className="otp-method__label">{selected.label}</span>
                  <span className="otp-method__hint">
                    Paying {formatMoney(payment.amount, payment.currency)} · {selected.hint}
                  </span>
                </div>
              </div>
            )}

            {selected && (
              <div className="pay-fields">
                {selected.fields.map((f) => (
                  <div className="field" key={f.key}>
                    <label className="field__label" htmlFor={`pay-${f.key}`}>
                      {f.key === 'expiry'
                        ? 'Expiry'
                        : f.key === 'cvv'
                          ? 'CVV'
                          : f.key === 'upiId'
                            ? 'UPI ID'
                            : f.key === 'bank'
                              ? 'Bank'
                              : f.key === 'mobile'
                                ? 'Mobile number'
                                : 'Card number'}
                    </label>
                    <input
                      id={`pay-${f.key}`}
                      className="otp-input otp-input--text"
                      placeholder={f.placeholder}
                      type={f.type ?? 'text'}
                      disabled={verifying}
                    />
                  </div>
                ))}
              </div>
            )}

            <div className="otp-section">
              {!otpSent ? (
                <button
                  className="btn btn--secondary btn--block"
                  onClick={handleSendOtp}
                  disabled={sendingOtp || verifying}
                >
                  {sendingOtp ? 'Sending OTP…' : 'Send OTP'}
                </button>
              ) : (
                <>
                  <div className="otp-banner">
                    <span className="otp-banner__label">Simulated OTP</span>
                    <span className="otp-banner__code mono">{CORRECT_OTP}</span>
                    <span className="otp-banner__hint">Enter it exactly to succeed; anything else fails.</span>
                  </div>
                  <div className="field">
                    <label className="field__label" htmlFor="pay-otp">
                      Enter OTP
                    </label>
                    <input
                      id="pay-otp"
                      className="otp-input otp-input--code"
                      inputMode="numeric"
                      maxLength={6}
                      placeholder="• • • • • •"
                      value={otp}
                      onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                      disabled={verifying}
                    />
                  </div>
                  <button className="btn btn--primary btn--block" onClick={() => void handleVerify()} disabled={verifying}>
                    {verifying ? 'Verifying…' : 'Verify & Pay'}
                  </button>
                  <div className="otp-resend">
                    {secondsLeft > 0 ? (
                      <span className="otp-resend__timer">Resend OTP in {secondsLeft}s</span>
                    ) : (
                      <button className="otp-resend__btn" onClick={handleSendOtp} disabled={sendingOtp || verifying}>
                        Resend OTP
                      </button>
                    )}
                  </div>
                </>
              )}
            </div>

            <button className="otp-back" onClick={handleBack} disabled={verifying}>
              ← Back to payment methods
            </button>
          </>
        )}
      </Modal>
    </div>
  )
}
