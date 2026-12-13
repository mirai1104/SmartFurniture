import { useEffect, useState } from 'react'
import { accountRequest, authenticatedRequest, type Profile } from '../services/accountApi'
import './Checkout.css'

type Item = { code: string, name: string, image: string, quantity: number, color?: string, size?: string, power?: number }
type Quote = { subtotal: number, vouchers: { code: string, name: string, percent: number }[] }
type Receipt = { id: number, total: number, paid: boolean, status: string }
const money = (value: number) => value.toLocaleString('vi-VN', { style: 'currency', currency: 'VND' })

export default function Checkout({ item, userId, back }: { item: Item, userId: number, back: () => void }) {
  const [details, setDetails] = useState<[Profile, Quote]>()
  const [error, setError] = useState('')
  const [voucher, setVoucher] = useState('')
  const [busy, setBusy] = useState(false)
  const [receipt, setReceipt] = useState<Receipt>()
  const { code, quantity, color, size, power } = item

  useEffect(() => {
    let active = true
    Promise.all([
      accountRequest<Profile>(userId),
      authenticatedRequest<Quote>(userId, '/orders/quote?code=' + encodeURIComponent(code) + '&quantity=' + quantity),
    ]).then(result => { if (active) setDetails(result) })
      .catch(e => { if (active) setError(e.message) })
    return () => { active = false }
  }, [userId, code, quantity])

  if (receipt) return <section className="checkout-result">
    <h1>Đặt hàng thành công</h1>
    <p>Đơn #{receipt.id} · {item.name} × {quantity}</p>
    <strong>{receipt.paid ? 'Đã thanh toán' : 'Thanh toán khi nhận hàng'} · {money(receipt.total)}</strong>
  </section>

  const change = <button type="button" className="order-back" disabled={busy} onClick={back}>Sửa lựa chọn sản phẩm</button>
  if (!details) return <section><p aria-live="polite">{error || 'Đang tải thông tin đơn hàng…'}</p>{change}</section>
  const [profile, quote] = details
  const percent = quote.vouchers.find(v => v.code === voucher)?.percent ?? 0
  const discount = Math.round(quote.subtotal * percent / 100)
  const total = quote.subtotal - discount

  async function submit(form: HTMLFormElement) {
    if (busy) return
    setBusy(true)
    setError('')
    const fields = new FormData(form)
    try {
      const result = await authenticatedRequest<Receipt>(userId, '/orders', {
        code, quantity, color, size, power, total, voucher: voucher || null,
        recipient: fields.get('recipient'), phone: fields.get('phone'), address: fields.get('address'),
        method: 'COD',
      })
      setReceipt(result)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không thể đặt hàng.')
      setBusy(false)
    }
  }

  return <form className="checkout" onSubmit={e => { e.preventDefault(); void submit(e.currentTarget) }}>
    <h1>Thông tin đơn hàng</h1>
    <fieldset disabled={busy}>
      <legend>Giao hàng</legend>
      <label>Người nhận<input name="recipient" autoComplete="name" required maxLength={255}
        defaultValue={profile.fullName ?? ''} /></label>
      <label>Số điện thoại<input name="phone" type="tel" autoComplete="tel" required pattern="[+]?[0-9]{9,15}"
        title="Nhập từ 9 đến 15 chữ số" defaultValue={profile.phone ?? ''} /></label>
      <label>Địa chỉ nhận hàng<input name="address" required maxLength={500} list="saved-addresses"
        defaultValue={profile.addresses[0] ?? ''} placeholder="Số nhà, đường, phường / xã, tỉnh / thành phố" /></label>
      <datalist id="saved-addresses">{profile.addresses.map(a => <option key={a} value={a} />)}</datalist>
      <h2>Phương thức thanh toán</h2>
      <p>Thanh toán khi nhận hàng (COD)</p>
    </fieldset>
    <fieldset className="invoice" disabled={busy}>
      <h2>Hóa đơn</h2>
      <div className="order-line">
        <img src={item.image} alt="" referrerPolicy="no-referrer" />
        <div><b>{item.name}</b><br />
          {[color, size, power != null && power + ' W'].filter(Boolean).join(' · ')}
          <div>{quantity} × {money(quote.subtotal / quantity)}</div>
          {change}
        </div>
      </div>
      <label>Voucher<select disabled={!quote.vouchers.length} value={voucher}
        onChange={e => setVoucher(e.target.value)}>
        <option value="">{quote.vouchers.length ? 'Không áp dụng' : 'Chưa có voucher phù hợp'}</option>
        {quote.vouchers.map(v => <option key={v.code} value={v.code}>{v.code} · Giảm {v.percent}% · {v.name}</option>)}
      </select></label>
      <div className="bill">Tạm tính <span>{money(quote.subtotal)}</span></div>
      <div className="bill">Giảm giá <span>−{money(discount)}</span></div>
      <strong className="bill">Tổng thanh toán <span>{money(total)}</span></strong>
      {error && <p role="alert">{error}</p>}
      <button className="primary" disabled={busy}>{busy ? 'Đang xử lý…' : 'Xác nhận đặt hàng'}</button>
    </fieldset>
  </form>
}
