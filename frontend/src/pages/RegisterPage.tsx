import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { register, requestRegistrationOtp, verifyRegistrationOtp } from '../services/authApi'

export default function RegisterPage() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [username, setUsername] = useState('')
  const [notice, setNotice] = useState('')
  const [token, setToken] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const step = token ? 3 : notice ? 2 : 1

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (loading) return
    const fields = new FormData(event.currentTarget)
    const value = (name: string) => String(fields.get(name) ?? '')
    setError('')
    setLoading(true)
    try {
      if (step === 1) {
        const address = value('email').trim().toLowerCase()
        const name = value('username').trim()
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(address)) return setError('Email không hợp lệ.')
        if (!name) return setError('Vui lòng nhập tên đăng nhập.')
        const result = await requestRegistrationOtp(address, name)
        setEmail(address)
        setUsername(name)
        setNotice(result.message)
      } else if (step === 2) {
        const otp = value('otpCode').trim()
        if (!/^\d{6}$/.test(otp)) return setError('Mã OTP phải gồm 6 chữ số.')
        setToken(await verifyRegistrationOtp(email, otp))
      } else {
        const password = value('password')
        const confirmation = value('confirmPassword')
        if (!password.trim() || !confirmation.trim()) return setError('Vui lòng nhập và xác nhận mật khẩu.')
        if (password !== confirmation) return setError('Mật khẩu xác nhận không khớp.')
        await register(email, token, password, confirmation)
        navigate('/login', { replace: true, state: { registered: true } })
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
        <form key={step} className="recovery" noValidate onSubmit={submit} aria-busy={loading}>
          <p className="eyebrow">Bước {step} / 3</p>
          <h1>{step === 1 ? 'Đăng ký' : step === 2 ? 'Xác nhận email' : 'Tạo mật khẩu'}</h1>
          {step === 1 && <>
            <label htmlFor="email">Email</label>
            <input id="email" name="email" type="email" autoComplete="email" defaultValue={email}
              placeholder="ban@example.com" maxLength={255} required disabled={loading} />
            <label htmlFor="username">Tên đăng nhập</label>
            <input id="username" name="username" autoComplete="username" defaultValue={username}
              placeholder="Nhập tên đăng nhập" maxLength={255} required disabled={loading} />
          </>}
          {step === 2 && <>
            <p role="status">{notice} Mã cho <strong>{email}</strong> có hiệu lực trong 5 phút.</p>
            <label htmlFor="otpCode">Mã OTP</label>
            <input id="otpCode" name="otpCode" autoComplete="one-time-code" inputMode="numeric"
              maxLength={6} placeholder="000000" required disabled={loading} />
          </>}
          {step === 3 && <>
            <label htmlFor="password">Mật khẩu</label>
            <input id="password" name="password" type="password" autoComplete="new-password" required disabled={loading} />
            <label htmlFor="confirmPassword">Xác nhận mật khẩu</label>
            <input id="confirmPassword" name="confirmPassword" type="password" autoComplete="new-password" required disabled={loading} />
          </>}
          {error && <p role="alert">{error}</p>}
          <button className="primary" disabled={loading}>
            {loading ? 'Đang xử lý…' : step === 1 ? 'Lấy mã' : step === 2 ? 'Xác nhận' : 'Tạo tài khoản'}
          </button>
          {step > 1 && <button type="button" disabled={loading} onClick={() => {
            setNotice('')
            setToken('')
            setError('')
          }}>Đổi thông tin hoặc lấy mã mới</button>}
        </form>
      </main>
    </>
  )
}
