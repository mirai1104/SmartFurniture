import { useEffect, useState } from 'react'
import Options from './Options'
import { getShopProduct, type ShopProductDetail } from '../services/productApi'
import { Link } from 'react-router'
import { countProduct, useCart, type CartItem } from '../useCart'

export function CartIcon() {
  return <svg width="23" height="23" viewBox="0 0 24 24" fill="none" stroke="currentColor"
    strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
    <path d="M2 3h3l3 13h11l3-10H6" />
    <circle cx="9" cy="20" r="1.2" /><circle cx="18" cy="20" r="1.2" />
  </svg>
}

export function CartLink() {
  const { items } = useCart()
  const count = items.reduce((sum, item) => sum + item.quantity, 0)
  return <Link className="cart-link" to="/cart" aria-label={'Giỏ hàng, ' + count + ' sản phẩm'}>
    <CartIcon />{count || ''}
  </Link>
}

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

function CartRow({ item, remove }: { item: CartItem, remove: () => void }) {
  const { items, update } = useCart()
  const [editing, setEditing] = useState(false)
  const [detail, setDetail] = useState<ShopProductDetail | null>(null)
  const [error, setError] = useState('')
  const [color, setColor] = useState(-1)
  const [size, setSize] = useState(-1)
  const [power, setPower] = useState(-1)
  const { code } = item
  const [input, setInput] = useState(String(item.quantity))
  const [exceeded, setExceeded] = useState(false)
  const otherQuantity = countProduct(items, code) - item.quantity
  const max = detail ? Math.max(0, detail.quantity - otherQuantity) : item.quantity
  const quantity = Math.min(Number(input), max)

  function changeQuantity(value: string) {
    if (!/^\d*$/.test(value)) return
    const number = Number(value)
    setExceeded(number > max)
    setInput(value === '' ? '' : String(Math.min(max, Math.max(1, number))))
  }

  useEffect(() => {
    if (!editing) return
    const controller = new AbortController()
    getShopProduct(code, controller.signal).then(data => {
      if (controller.signal.aborted) return
      if (!data) {
        setError('Sản phẩm không còn được bán.')
        return
      }
      setColor(data.colors.findIndex(c => c.name === item.color))
      setSize(data.sizes.findIndex(s => s === item.size))
      setPower(data.powers.findIndex(w => w === item.power))
      setDetail(data)
    }).catch(() => {
      if (!controller.signal.aborted) setError('Không tải được lựa chọn. Vui lòng thử lại.')
    })
    return () => controller.abort()
  }, [editing, code, item.color, item.size, item.power])

  function close() {
    setInput(String(item.quantity))
    setExceeded(false)
    setEditing(false)
    setDetail(null)
    setError('')
  }

  const image = detail ? detail.colors[color]?.image || detail.product.image : item.image
  function save() {
    if (!detail || !quantity) return
    const { colors, sizes, powers, product } = detail
    if ((colors.length && color < 0) || (sizes.length && size < 0) || (powers.length && power < 0)) {
      setError('Lựa chọn cũ không còn bán. Vui lòng chọn lại các mục còn thiếu.')
      return
    }
    try {
      const saved = update(item, {
        ...item, quantity, image, name: product.name, price: product.price,
        color: colors[color]?.name, size: sizes[size], power: powers[power],
      }, detail.quantity)
      if (!saved) {
        setError('Không thể cập nhật. Vui lòng kiểm tra giỏ hàng. Tồn kho hiện tại là ' + detail.quantity + '.')
        return
      }
      close()
    } catch {
      setError('Không thể lưu thay đổi vào trình duyệt.')
    }
  }

  return <article>
    <img src={image} alt="" referrerPolicy="no-referrer" />
    <div>
      <Link to={'/products/' + encodeURIComponent(code)}><b>{item.name}</b></Link>
      {!detail && <div>{[item.color, item.size, item.power != null && item.power + ' W'].filter(Boolean).join(' · ')}</div>}
      {detail ? money.format(detail.product.price) : item.quantity + ' × ' + money.format(item.price)}
      {editing ? <>
        {detail ? <>
          <Options label="Màu sắc" values={detail.colors.map(c => c.name)} index={color} change={setColor} />
          <Options label="Kích thước" values={detail.sizes} index={size} change={setSize} />
          <Options label="Công suất" values={detail.powers.map(w => w + ' W')} index={power} change={setPower} />
          <div className="cart-quantity">
            <b>Số lượng</b>
            <div className="stepper">
              <button aria-label="Giảm số lượng" disabled={quantity <= 1}
                onClick={() => changeQuantity(String(quantity - 1))}>−</button>
              <input aria-label="Số lượng" inputMode="numeric" disabled={!max}
                value={max && !input ? '' : quantity}
                onChange={e => changeQuantity(e.target.value)}
                onBlur={() => { if (!input) changeQuantity('1') }} />
              <button aria-label="Tăng số lượng" disabled={!max}
                onClick={() => changeQuantity(String(quantity + 1))}>+</button>
            </div>
            <span>Tối đa {max}</span>
          </div>
          {!max ? <p role="alert">{detail.quantity === 0 ? 'Sản phẩm đã hết hàng.' :
            'Các dòng khác cùng mã đã đạt giới hạn tồn kho.'}</p>
            : (exceeded || Number(input) > max) && <p role="alert">
              Vượt quá tồn kho. Số lượng đã được điều chỉnh về {max}.
            </p>}
        </> : !error && <p aria-live="polite">Đang tải lựa chọn…</p>}
        {error && <p role="alert">{error}</p>}
        <div className="cart-actions">
          {detail && <button className="primary" disabled={!quantity} onClick={save}>Lưu thay đổi</button>}
          <button onClick={close}>Hủy</button>
        </div>
      </> : <div className="cart-actions">
        <button onClick={() => setEditing(true)}>Chỉnh sửa</button>
        <button onClick={remove} aria-label={'Xóa ' + item.name}>Xóa</button>
      </div>}
    </div>
  </article>
}

export default function Cart() {
  const { items, remove } = useCart()
  return <main className="cart-page">
    <Link to="/">← Tiếp tục mua sắm</Link>
    <h1>Giỏ hàng</h1>
    {!items.length ? <p>Giỏ hàng đang trống.</p> : <>
      {items.map((item, i) => <CartRow key={JSON.stringify(item)} item={item} remove={() => remove(i)} />)}
      <h2>Tạm tính {money.format(items.reduce((sum, item) => sum + item.quantity * item.price, 0))}</h2>
    </>}
  </main>
}
