import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { getShopProduct, type ShopProductDetail } from '../services/productApi'
import { countProduct, useCart } from '../useCart'
import { CartIcon } from './Cart'

import Options from './Options'
import { useAuth } from '../context/useAuth'
import Checkout from './Checkout'

function Details({ detail }: { detail: ShopProductDetail }) {
  const { product, colors, sizes, powers } = detail
  const { items, add } = useCart()
  const [color, setColor] = useState(0)
  const [size, setSize] = useState(0)
  const [power, setPower] = useState(0)
  const [input, setInput] = useState('1')
  const [warning, setWarning] = useState('')
  const [added, setAdded] = useState(0)
  const inCart = countProduct(items, product.code)
  const { user } = useAuth()
  const [checkout, setCheckout] = useState(false)
  const max = detail.quantity
  const quantity = max ? Math.min(Number(input), max) : 0
  const image = colors[color]?.image || product.image

  function update(value: string) {
    setAdded(0)
    if (!/^\d*$/.test(value)) {
      setWarning('Vui lòng nhập số nguyên dương.')
      return
    }
    const n = Number(value)
    setWarning(n > max ? 'Vượt quá tồn kho. Bạn có thể thêm tối đa ' + max + ' sản phẩm.' : '')
    setInput(value === '' ? '' : String(Math.min(max, Math.max(1, n))))
  }

  function buy() {
    try {
      const saved = add({
        code: product.code, name: product.name, price: product.price, image,
        color: colors[color]?.name, size: sizes[size], power: powers[power], quantity,
      }, detail.quantity)
      if (!saved) {
        setWarning('Số lượng trong giỏ đã thay đổi. Vui lòng kiểm tra lại.')
        return
      }
      setAdded(quantity)
      setInput('1')
      setWarning('')
    } catch {
      setWarning('Không thể lưu giỏ hàng. Vui lòng kiểm tra bộ nhớ trình duyệt.')
    }
  }

  if (checkout && user) return <Checkout key={user.userId} userId={user.userId}
    item={{ code: product.code, name: product.name, image, quantity, color: colors[color]?.name,
      size: sizes[size], power: powers[power] }} back={() => setCheckout(false)} />

  const specs = [
    ['Mã sản phẩm', product.code], ['Loại sản phẩm', product.category],
    ['Không gian', product.rooms.join(', ')], ['Chất liệu', detail.material],
    ['Xuất xứ', detail.origin],
    ['Bảo hành', detail.warrantyMonths ? detail.warrantyMonths + ' tháng' : 'Không bảo hành'],
  ]

  return <div className="product-details">
    <div className="product-gallery">
      <img className="product-photo" src={image} alt={[product.name, colors[color]?.name].filter(Boolean).join(' – ')}
        referrerPolicy="no-referrer" />
      {colors.length > 1 && <div className="product-thumbnails" role="group" aria-label="Ảnh theo màu">
        {colors.map((c, i) => <button key={c.name} aria-pressed={i === color}
          aria-label={'Chọn màu ' + c.name} onClick={() => setColor(i)}>
          <img src={c.image || product.image} alt="" referrerPolicy="no-referrer" />
          {c.name}
        </button>)}
      </div>}
    </div>
    <div className="product-purchase">
      <span>{product.brand}</span>
      <h1>{product.name}</h1>
      <strong>{product.price.toLocaleString('vi-VN', { style: 'currency', currency: 'VND' })}</strong>
      <span>{detail.quantity ? 'Còn ' + detail.quantity + ' sản phẩm' : 'Hết hàng'}</span>
      <Options label="Màu sắc" values={colors.map(c => c.name)} index={color} change={setColor} />
      <Options label="Kích thước" values={sizes} index={size} change={setSize} />
      <Options label="Công suất" values={powers.map(w => w + ' W')} index={power} change={setPower} />
      <div className="purchase">
        <label htmlFor="quantity">Số lượng</label>
        <div className="stepper">
          <button aria-label="Giảm số lượng" disabled={quantity <= 1}
            onClick={() => update(String(quantity - 1))}>−</button>
          <input id="quantity" inputMode="numeric" disabled={!max}
            value={max && input === '' ? '' : quantity}
            onChange={e => update(e.target.value)} onBlur={() => { if (!input) update('1') }} />
          <button aria-label="Tăng số lượng" disabled={!max}
            onClick={() => update(String(quantity + 1))}>+</button>
        </div>
        <button className="primary add-cart" disabled={!quantity || quantity + inCart > max} onClick={buy}>
          <CartIcon />Thêm vào giỏ hàng
        </button>
      </div>
      <button className="primary direct-order" disabled={!quantity} onClick={() => {
        setCheckout(true)
        window.scrollTo(0, 0)
      }}>Đặt hàng</button>
      {checkout && !user && <p><Link to="/login">Đăng nhập</Link> để đặt hàng.</p>}
      {warning && <p className="stock-warning" role="alert">{warning}</p>}
      <div aria-live="polite">
        {!!added && <>Đã thêm {added} sản phẩm. </>}
        {!!inCart && <Link to="/cart">Trong giỏ có {inCart} sản phẩm cùng mã</Link>}
        {!!inCart && quantity + inCart > max && <div>Không đủ hàng để thêm vào giỏ.</div>}
      </div>
      <dl>
        {specs.map(([label, value]) => value && <div key={label}>
          <dt>{label}</dt><dd>{value}</dd>
        </div>)}
      </dl>
    </div>
    {detail.description && <section className="product-description">
      <h2>Mô tả sản phẩm</h2>
      <p>{detail.description}</p>
    </section>}
  </div>
}

function ProductContent({ code }: { code: string }) {
  const [result, setResult] = useState<ShopProductDetail | null | 'loading' | 'error'>('loading')
  const [attempt, setAttempt] = useState(0)
  useEffect(() => {
    window.scrollTo(0, 0)
    const controller = new AbortController()
    getShopProduct(code, controller.signal).then(data => {
      if (!controller.signal.aborted) setResult(data)
    }).catch(() => {
      if (!controller.signal.aborted) setResult('error')
    })
    return () => controller.abort()
  }, [code, attempt])

  if (result === 'loading') return <p aria-live="polite">Đang tải chi tiết sản phẩm…</p>
  if (result === 'error') return <p role="alert">Không thể tải chi tiết sản phẩm. <button onClick={() => {
    setResult('loading')
    setAttempt(n => n + 1)
  }}>Thử lại</button></p>
  if (!result) return <p role="alert">Sản phẩm này không còn hiển thị trong cửa hàng.</p>
  return <Details detail={result} />
}

export default function ProductPage() {
  const { code = '' } = useParams()
  return <main className="product-page">
    <Link to="/">← Tất cả sản phẩm</Link>
    <ProductContent key={code} code={code} />
  </main>
}
