import { useEffect, useState } from 'react'
import { Navigate } from 'react-router'
import { useAuth } from '../context/useAuth'
import { deleteItem, listCatalog, saveItem, type CatalogItem, type Kind } from '../services/productApi'
import './ProductsPage.css'

const labels = { CATEGORY: 'Loại sản phẩm', ROOM: 'Không gian' }

export default function CatalogPage() {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (user.role !== 'ADMIN') return <Navigate to="/" replace />
  return <CatalogManager />
}

function CatalogManager() {
  const [items, setItems] = useState<CatalogItem[]>([])
  const [kind, setKind] = useState<Kind>('CATEGORY')
  const [editing, setEditing] = useState<CatalogItem | null>(null)
  const [name, setName] = useState('')
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const label = labels[kind].toLowerCase()
  const rows = items.filter(item => item.kind === kind)

  useEffect(() => {
    let active = true
    listCatalog()
      .then(data => { if (active) setItems(data) })
      .catch(err => { if (active) setError(err.message) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  function edit(item: CatalogItem | null) {
    setEditing(item)
    setName(item?.name ?? '')
    setError('')
    setMessage('')
  }

  async function change(remove?: CatalogItem) {
    if (remove && !window.confirm('Xóa ' + label + ' “' + remove.name + '”?')) return
    setBusy(true)
    setError('')
    setMessage('')
    try {
      const result = remove ? await deleteItem(remove) : await saveItem(kind, name.trim(), editing?.id)
      setItems(current => {
        const rest = current.filter(item => item.id !== result.id)
        return remove ? rest : [result, ...rest].sort((a, b) => a.name.localeCompare(b.name, 'vi'))
      })
      edit(null)
      setMessage((remove ? 'Đã xóa ' : editing ? 'Đã cập nhật ' : 'Đã thêm ') + result.name + '.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể lưu thay đổi.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="products">
      <div className="product-title"><h1>Quản lý danh mục</h1></div>
      <nav className="catalog-tabs" aria-label="Nhóm danh mục">
        {(['CATEGORY', 'ROOM'] as const).map(key =>
          <button key={key} disabled={busy || loading} aria-pressed={key === kind}
            onClick={() => { if (kind !== key) { setKind(key); edit(null) } }}>{labels[key]}</button>)}
      </nav>
      <form className="catalog-form" onSubmit={event => { event.preventDefault(); void change() }}>
        <label>Tên {label} {editing ? '· ' + editing.code : '(mã tự sinh)'}
          <input required maxLength={120} disabled={busy || loading} value={name}
            placeholder={kind === 'CATEGORY' ? 'Ví dụ: Bàn' : 'Ví dụ: Phòng khách'}
            onChange={event => setName(event.target.value)} />
        </label>
        <div className="product-actions">
          {editing && <button disabled={busy} type="button" onClick={() => edit(null)}>Hủy</button>}
          <button className="primary" disabled={busy || loading || !name.trim()}>
            {editing ? 'Lưu thay đổi' : 'Thêm ' + label}
          </button>
        </div>
      </form>
      {error && <p role="alert">{error}</p>}
      {message && <p role="status">{message}</p>}
      {loading ? <p>Đang tải danh mục…</p> : rows.length ? (
        <div className="product-table">
          <table aria-label={labels[kind]}>
            <thead><tr><th>Mã {label}</th><th>Tên {label}</th><th>Thao tác</th></tr></thead>
            <tbody>{rows.map(item => <tr key={item.id}>
              <td>{item.code}</td><td>{item.name}</td>
              <td><div className="product-actions">
                <button disabled={busy} onClick={() => edit(item)}>Cập nhật</button>
                <button className="catalog-delete" disabled={busy || !!editing}
                  onClick={() => void change(item)}>Xóa</button>
              </div></td>
            </tr>)}</tbody>
          </table>
        </div>
      ) : !error && <p>Chưa có {label} nào.</p>}
    </main>
  )
}
