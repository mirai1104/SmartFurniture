import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../context/useAuth'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const { state } = useLocation()
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [visible, setVisible] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (loading) return
    const fields = new FormData(event.currentTarget)
    const email = String(fields.get('email') ?? '').trim()
    const password = String(fields.get('password') ?? '')
    if (!email) return setError('Vui lòng nhập email.')
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return setError('Email không hợp lệ.')
    if (!password.trim()) return setError('Vui lòng nhập mật khẩu.')

    setError('')
    setLoading(true)
    try {
      await login({ email, password })
      navigate('/', { replace: true, state: { loggedIn: true } })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Đăng nhập thất bại.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <>
      <header><Link to="/">← Trang chủ</Link></header>
      <main className="login">
        <div className="scene" />
        <form noValidate onSubmit={submit} aria-busy={loading}>
          <h1>Đăng nhập</h1>
          {state?.registered ? <p role="status">Đăng ký tài khoản thành công</p> : state?.passwordReset
            ? <p role="status">Đặt lại mật khẩu thành công</p>
            : <p>Chào mừng bạn trở lại Smart Furniture.</p>}
          {error && <div role="alert">{error}</div>}
          <label htmlFor="email">Email</label>
          <input id="email" name="email" type="email" required autoComplete="username"
            placeholder="ban@example.com" disabled={loading} />
          <div className="row">
            <label htmlFor="password">Mật khẩu</label>
            <Link to="/forgot-password">Quên mật khẩu</Link>
          </div>
          <div className="password">
            <input id="password" type={visible ? 'text' : 'password'} name="password"
              required autoComplete="current-password" placeholder="Nhập mật khẩu" disabled={loading} />
            <button type="button" onClick={() => setVisible(!visible)}
              aria-label={visible ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}>
              <svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true">
                <path d="M2 12Q12 -3 22 12Q12 27 2 12Z" />
                <circle cx="12" cy="12" r="3" />
                {visible && <path d="M3 3L21 21" />}
              </svg>
            </button>
          </div>
          <button className="primary" disabled={loading}>{loading ? 'Đang đăng nhập…' : 'Đăng nhập'}</button>
          <div className="row">Chưa có tài khoản? <Link to="/register">Đăng ký</Link></div>
        </form>
      </main>
    </>
  )
}
