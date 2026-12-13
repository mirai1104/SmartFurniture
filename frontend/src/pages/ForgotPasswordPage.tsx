import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { forgotPassword, resetPassword } from '../services/authApi'

export default function ForgotPasswordPage() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (loading) return
    const fields = new FormData(event.currentTarget)
    const address = String(fields.get('email') ?? '').trim()
    const otpCode = String(fields.get('otpCode') ?? '').trim()
    const password = String(fields.get('newPassword') ?? '')

    if (!email) {
      if (!address) return setError('Vui lòng nhập email.')
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(address)) return setError('Email không hợp lệ.')
    } else {
      if (!/^\d{6}$/.test(otpCode)) return setError('Mã OTP phải gồm 6 chữ số.')
      if (!password.trim() || password.length < 6) return setError('Mật khẩu mới phải có ít nhất 6 ký tự.')
      if (password !== fields.get('confirmPassword')) return setError('Mật khẩu xác nhận không khớp.')
    }

    setError('')
    setLoading(true)
    try {
      if (email) {
        await resetPassword(email, otpCode, password)
        navigate('/login', { replace: true, state: { passwordReset: true } })
      } else {
        await forgotPassword(address)
        setEmail(address)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Vui lòng thử lại.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <>
      <header><Link to="/login">← Đăng nhập</Link></header>
      <main className="login">
        <div className="scene" />
        <form className="recovery" noValidate onSubmit={submit} aria-busy={loading}>
          <p className="eyebrow">Bước {email ? 2 : 1} / 2</p>
          <h1>{email ? 'Đặt lại mật khẩu' : 'Quên mật khẩu'}</h1>
          {email ? (
            <>
              <p>Nhập mã OTP của tài khoản <strong>{email}</strong>. Mã có hiệu lực trong 10 phút.</p>
              <button type="button" disabled={loading} onClick={() => {
                setEmail('')
                setError('')
              }}>Đổi email hoặc yêu cầu mã mới</button>
              <label htmlFor="otpCode">Mã OTP</label>
              <input id="otpCode" name="otpCode" inputMode="numeric" autoComplete="one-time-code"
                placeholder="000000" maxLength={6} required disabled={loading} />
              <label htmlFor="newPassword">Mật khẩu mới</label>
              <input id="newPassword" name="newPassword" type="password" autoComplete="new-password"
                placeholder="Ít nhất 6 ký tự" minLength={6} required disabled={loading} />
              <label htmlFor="confirmPassword">Xác nhận mật khẩu mới</label>
              <input id="confirmPassword" name="confirmPassword" type="password" autoComplete="new-password"
                placeholder="Nhập lại mật khẩu mới" minLength={6} required disabled={loading} />
            </>
          ) : (
            <>
              <p>Nhập email đã đăng ký để nhận mã xác nhận đặt lại mật khẩu.</p>
              <label htmlFor="email">Email</label>
              <input id="email" name="email" type="email" autoComplete="username"
                placeholder="ban@example.com" required disabled={loading} />
            </>
          )}
          {error && <p role="alert">{error}</p>}
          <button className="primary" disabled={loading}>
            {loading ? 'Đang xử lý…' : email ? 'Đặt lại mật khẩu' : 'Gửi mã xác nhận'}
          </button>
        </form>
      </main>
    </>
  )
}
