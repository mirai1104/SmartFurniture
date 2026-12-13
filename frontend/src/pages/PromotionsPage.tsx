import { useEffect, useState, type FormEvent } from 'react'
import { Navigate } from 'react-router'
import { useAuth } from '../context/useAuth'
import { deletePromotion, listPromotions, savePromotion, type Promotion } from '../services/productApi'
import './ProductsPage.css'
import './PromotionsPage.css'

const calendar = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' })
const date = (iso: string) => iso.split('-').reverse().join('/')

function status(item: Promotion, today: string) {
  if (item.expiresOn < today) return 'Hết hạn'
  if (item.usedCount >= item.usageLimit) return 'Hết lượt'
  if (item.startsOn > today) return 'Sắp diễn ra'
  return 'Đang áp dụng'
}

export default function PromotionsPage() {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (user.role !== 'ADMIN') return <Navigate to="/" replace />
  return <PromotionManager />
}

function PromotionManager() {
  const [items, setItems] = useState<Promotion[]>([])
  const [editing, setEditing] = useState<Promotion | 'new' | null>(null)
  const current = editing === 'new' ? null : editing
  const [busy, setBusy] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [today, setToday] = useState(() => calendar.format(new Date()))

  useEffect(() => {
    let active = true
    const timer = setInterval(() => setToday(calendar.format(new Date())), 30000)
    listPromotions()
      .then(data => { if (active) setItems(data) })
      .catch(err => { if (active) setError(err.message) })
      .finally(() => { if (active) setBusy(false) })
    return () => { active = false; clearInterval(timer) }
  }, [])

  function edit(value: typeof editing) {
    setError('')
    setNotice('')
    setEditing(value)
  }

  async function change(action: () => Promise<Promotion>, removing = false) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      const saved = await action()
      setItems(rows => {
        const rest = rows.filter(row => row.id !== saved.id)
        return removing ? rest : [saved, ...rest].sort((a, b) => b.id - a.id)
      })
      setEditing(null)
      setNotice((removing ? 'Đã xóa ' : current ? 'Đã cập nhật ' : 'Đã thêm ') + saved.code + '.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể lưu thay đổi.')
    } finally {
      setBusy(false)
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const field = (key: string) => String(data.get(key)).trim()
    if (!field('name')) return setError('Vui lòng nhập tên khuyến mãi.')
    if (field('expiresOn') < field('startsOn')) return setError('Hạn sử dụng không được trước ngày bắt đầu.')
    void change(() => savePromotion({
      code: field('code'), name: field('name'), discountPercent: Number(field('discountPercent')),
      minimumOrder: Number(field('minimumOrder')), usageLimit: Number(field('usageLimit')),
      startsOn: field('startsOn'), expiresOn: field('expiresOn'),
    }, current?.id))
  }

  return (
    <main className="products promotions">
      <div className="product-title">
        <h1>Quản lý khuyến mãi</h1>
        {!editing && <button className="primary" disabled={busy} onClick={() => edit('new')}>Thêm khuyến mãi</button>}
      </div>
      {editing && <form onSubmit={submit}>
        <h2 className="wide">{current ? 'Cập nhật khuyến mãi #' + current.id : 'Thêm khuyến mãi'}</h2>
        <label>Tên khuyến mãi<input autoFocus required name="name" maxLength={120} defaultValue={current?.name} /></label>
        <label>Mã voucher<input required name="code" maxLength={32} pattern="[A-Za-z0-9_\\-]+"
          title="Dùng chữ cái không dấu, số, dấu gạch ngang hoặc gạch dưới" placeholder="Ví dụ SOFA15" defaultValue={current?.code} /></label>
        <label>Mức giảm (%)<input required name="discountPercent" type="number" min="1" max="100" defaultValue={current?.discountPercent} /></label>
        <label>Đơn tối thiểu (đ)<input required name="minimumOrder" type="number" min="0" max="999999999999" defaultValue={current?.minimumOrder ?? 0} /></label>
        <label>Tổng số lượt dùng<input required name="usageLimit" type="number" min={Math.max(1, current?.usedCount ?? 0)}
          max="2147483647" defaultValue={current?.usageLimit} /></label>
        <label>Ngày bắt đầu<input required name="startsOn" type="date" defaultValue={current?.startsOn ?? today} /></label>
        <label>Dùng đến hết ngày<input required name="expiresOn" type="date" min={today} defaultValue={current?.expiresOn} /></label>
        <div className="wide product-actions">
          <button type="button" disabled={busy} onClick={() => edit(null)}>Hủy</button>
          <button className="primary" disabled={busy}>{busy ? 'Đang lưu…' : current ? 'Lưu thay đổi' : 'Tạo voucher'}</button>
        </div>
      </form>}
      {error && <p role="alert">{error}</p>}
      {notice && <p role="status">{notice}</p>}
      {items.length ? <div className="product-table">
        <table aria-label="Danh sách khuyến mãi">
          <thead><tr><th>Khuyến mãi</th><th>Ưu đãi</th><th>Thời gian áp dụng</th><th>Đã dùng / Tổng</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
          <tbody>{items.map(item => {
            const label = status(item, today)
            return <tr key={item.id}>
              <td><strong>{item.code}</strong><br/>#{item.id} · {item.name}</td>
              <td>Giảm {item.discountPercent}%<br/>{item.minimumOrder ? 'Từ ' + item.minimumOrder.toLocaleString('vi-VN') + ' đ' : 'Mọi đơn hàng'}</td>
              <td>{date(item.startsOn)} – {date(item.expiresOn)}</td>
              <td>{item.usedCount} / {item.usageLimit}
                <progress aria-label="Lượt đã dùng" value={item.usedCount} max={item.usageLimit} /></td>
              <td><span className={label === 'Đang áp dụng' ? '' : 'INACTIVE'}>{label}</span></td>
              <td><div className="product-actions">
                <button disabled={busy || !!editing} onClick={() => edit(item)}>Cập nhật</button>
                <button className="catalog-delete" disabled={busy || !!editing} onClick={() => {
                  if (window.confirm('Xóa vĩnh viễn voucher ' + item.code + '?')) void change(() => deletePromotion(item.id), true)
                }}>Xóa</button>
              </div></td>
            </tr>
          })}</tbody>
        </table>
      </div> : !error && !editing && <p>{busy ? 'Đang tải khuyến mãi…' : 'Chưa có khuyến mãi. Chọn “Thêm khuyến mãi” để tạo voucher đầu tiên.'}</p>}
    </main>
  )
}
