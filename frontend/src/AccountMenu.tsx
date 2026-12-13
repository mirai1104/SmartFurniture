import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { useAuth, type User } from './context/useAuth'
import { accountRequest, type Profile } from './services/accountApi'
import './AccountMenu.css'

const titles = { profile: 'Thông tin cá nhân', password: 'Đổi mật khẩu' }

export default function AccountMenu({ user }: { user: User }) {
  const { logout } = useAuth()
  const menu = useRef<HTMLDetailsElement>(null)
  const [mode, setMode] = useState<keyof typeof titles>()
  const name = user.fullName || user.email

  useEffect(() => {
    function dismiss(event: Event) {
      if (menu.current && !menu.current.contains(event.target as Node)) menu.current.open = false
    }
    document.addEventListener('pointerdown', dismiss)
    document.addEventListener('focusin', dismiss)
    return () => {
      document.removeEventListener('pointerdown', dismiss)
      document.removeEventListener('focusin', dismiss)
    }
  }, [])

  return <>
    <details className="account-menu" ref={menu} onKeyDown={event => {
      if (event.key === 'Escape') event.currentTarget.open = false
    }}>
      <summary aria-label={'Tài khoản ' + name}>
        <b>{name.trim().charAt(0).toUpperCase()}</b><strong>{name}</strong>
      </summary>
      <div>
        <button onClick={() => setMode('profile')}>Thay đổi thông tin cá nhân</button>
        <button onClick={() => setMode('password')}>Đổi mật khẩu</button>
        <button onClick={logout}>Đăng xuất</button>
      </div>
    </details>
    {mode && <AccountDialog user={user} mode={mode} close={() => {
      setMode(undefined)
      menu.current?.querySelector('summary')?.focus()
    }} />}
  </>
}

function AccountDialog({ user, mode, close }: {
  user: User
  mode: keyof typeof titles
  close: () => void
}) {
  const { updateName } = useAuth()
  const dialog = useRef<HTMLDialogElement>(null)
  const nextId = useRef(0)
  const [profile, setProfile] = useState<Profile>()
  const [rows, setRows] = useState<{ id: number, value: string }[]>([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const editing = mode === 'profile'

  useEffect(() => {
    dialog.current?.showModal()
    let active = true
    accountRequest<Profile>(user.userId).then(data => {
      if (!active) return
      setProfile(data)
      setRows(data.addresses.map(value => ({ id: nextId.current++, value })))
    }).catch(err => { if (active) setError(err.message) })
    return () => { active = false }
  }, [user.userId])

  function clearNotice() {
    setError('')
    setSuccess('')
  }

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const data = Object.fromEntries(new FormData(form))
    clearNotice()
    setBusy(true)
    try {
      if (editing) {
        const addresses = rows.map(row => row.value.trim())
        if (!String(data.fullName).trim()) throw new Error('Vui lòng nhập họ tên.')
        if (addresses.includes('')) throw new Error('Hãy điền hoặc xóa dòng địa chỉ còn trống.')
        const saved = await accountRequest<Profile>(user.userId, '', {
          ...data, addresses, phone: String(data.phone).replace(/[ .-]/g, ''),
        })
        updateName(saved.fullName ?? '')
        setSuccess('Đã lưu thông tin cá nhân.')
      } else {
        if (data.newPassword !== data.confirmPassword) throw new Error('Mật khẩu nhập lại không khớp.')
        await accountRequest(user.userId, '/password', data)
        form.reset()
        setSuccess('Đã đổi mật khẩu.')
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể lưu thay đổi.')
    } finally {
      setBusy(false)
    }
  }

  return <dialog ref={dialog} className="account-dialog" aria-labelledby="account-title"
    onCancel={event => { if (busy) event.preventDefault() }} onClose={close}>
    <button className="account-close" aria-label="Đóng" disabled={busy} onClick={close}>×</button>
    <h2 id="account-title">{titles[mode]}</h2>
    <p>{user.email}</p>
    <form onSubmit={save} onInput={clearNotice}>
      {!profile ? !error && 'Đang tải…' : !editing && !profile.hasPassword ?
        <p>Bạn chưa có mật khẩu. <Link to="/forgot-password">Tạo mật khẩu qua email</Link></p> :
        <fieldset disabled={busy}>
          {editing ? <>
            <label>Họ và tên<input name="fullName" autoComplete="name" required maxLength={255}
              defaultValue={profile.fullName ?? ''} /></label>
            <label>Số điện thoại<input type="tel" name="phone" autoComplete="tel"
              pattern="[+]?[0-9](?:[ .\-]?[0-9]){8,14}" title="Nhập từ 9 đến 15 chữ số"
              defaultValue={profile.phone ?? ''} /></label>
            <h3>Địa chỉ</h3>
            {rows.map(({ id, value }, index) => <div className="address-line" key={id}>
              <textarea aria-label={'Địa chỉ ' + (index + 1)} value={value} required maxLength={500}
                autoFocus={!value}
                placeholder="Số nhà, đường, phường/xã, tỉnh/thành phố"
                onChange={event => setRows(rows.map(row => row.id === id ? { id, value: event.target.value } : row))} />
              <button type="button" aria-label={'Xóa địa chỉ ' + (index + 1)} onClick={() => {
                clearNotice()
                setRows(rows.filter(row => row.id !== id))
              }}>Xóa</button>
            </div>)}
            <button type="button" onClick={() => {
              clearNotice()
              setRows([...rows, { id: nextId.current++, value: '' }])
            }}>+ Thêm địa chỉ</button>
          </> : <>
            <label>Mật khẩu hiện tại<input type="password" name="currentPassword" autoComplete="current-password" required /></label>
            <label>Mật khẩu mới<input type="password" name="newPassword" autoComplete="new-password" required minLength={6} placeholder="Ít nhất 6 ký tự" /></label>
            <label>Nhập lại mật khẩu mới<input type="password" name="confirmPassword" autoComplete="new-password" required /></label>
          </>}
          <button className="primary" disabled={busy}>{busy ? 'Đang lưu…' : editing ? 'Lưu thay đổi' : titles.password}</button>
        </fieldset>}
      {error && <p role="alert">{error}</p>}
      {success && <p role="status">{success}</p>}
    </form>
  </dialog>
}
