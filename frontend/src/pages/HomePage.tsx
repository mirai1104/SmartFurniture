import { useEffect, useState } from 'react'
import { listShopProducts, type ShopProduct } from '../services/productApi'
import { searchKey } from '../searchKey'
import { CartIcon } from './Cart'
import './HomePage.css'
import { Link, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../context/useAuth'

const price = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

function ProductShelf() {
  const [products, setProducts] = useState<ShopProduct[]>([])
  const [status, setStatus] = useState<'loading' | 'ready' | 'error'>('loading')
  const [attempt, setAttempt] = useState(0)
  const [query, setQuery] = useState('')
  const [room, setRoom] = useState('')
  const [category, setCategory] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    listShopProducts(controller.signal).then(items => {
      if (controller.signal.aborted) return
      setProducts(items)
      setStatus('ready')
    }).catch(() => {
      if (!controller.signal.aborted) setStatus('error')
    })
    return () => controller.abort()
  }, [attempt])

  const rooms = [...new Set(products.flatMap(p => p.rooms))].sort((a, b) => a.localeCompare(b, 'vi'))
  const categories = [...new Set(products.map(p => p.category))].sort((a, b) => a.localeCompare(b, 'vi'))
  const keyword = searchKey(query)
  const results = products.filter(p =>
    (!room || p.rooms.includes(room)) &&
    (!category || p.category === category) &&
    (!keyword || [p.name, p.brand, p.code].some(field => searchKey(field).includes(keyword)))
  )

  return <section className="shelf" aria-label="Sản phẩm">
    <div className="shelf-tools" role="search">
      <div className="shelf-search">
        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
          <circle cx="10" cy="10" r="7" /><path d="m15 15 6 6" />
        </svg>
        <input type="search" aria-label="Tìm sản phẩm" placeholder="Tìm theo tên, mã hoặc thương hiệu"
          value={query} onChange={e => setQuery(e.target.value)} />
      </div>
      <select aria-label="Không gian" value={room} onChange={e => setRoom(e.target.value)}>
        <option value="">Mọi không gian</option>
        {rooms.map(item => <option key={item}>{item}</option>)}
      </select>
      <select aria-label="Loại sản phẩm" value={category} onChange={e => setCategory(e.target.value)}>
        <option value="">Mọi loại sản phẩm</option>
        {categories.map(item => <option key={item}>{item}</option>)}
      </select>
    </div>
    {status === 'loading' && <p aria-live="polite">Đang tải sản phẩm…</p>}
    {status === 'error' && <p role="alert">Không thể tải sản phẩm. <button onClick={() => {
      setStatus('loading')
      setAttempt(n => n + 1)
    }}>Thử lại</button></p>}
    {status === 'ready' && <>
      <div className="shelf-summary">
        <span aria-live="polite">{!products.length ? 'Chưa có sản phẩm.' :
          results.length ? results.length + ' sản phẩm' : 'Không tìm thấy sản phẩm phù hợp.'}</span>
        {(room || category || query) && <button onClick={() => {
          setQuery('')
          setRoom('')
          setCategory('')
        }}>Xóa bộ lọc và từ khóa</button>}
      </div>
      <div className="shelf-grid">
        {results.map(p => <article key={p.code}>
          <img src={p.image} alt={p.name} loading="lazy" referrerPolicy="no-referrer" />
          <small>{p.brand}</small>
          <h2><Link to={'/products/' + encodeURIComponent(p.code)}>
            {p.name}<span className="shelf-cart"><CartIcon /></span>
          </Link></h2>
          <strong>{price.format(p.price)}</strong>
        </article>)}
      </div>
    </>}
  </section>
}

export default function HomePage() {
  const { user } = useAuth()
  const { state } = useLocation()
  const navigate = useNavigate()

  useEffect(() => {
    if (!state?.loggedIn) return
    const timer = setTimeout(() => navigate('/', { replace: true }), 3500)
    return () => clearTimeout(timer)
  }, [state, navigate])

  return (
    <main className="storefront">
      {user && state?.loggedIn && <div role="status">Đăng nhập thành công</div>}
      <section className="home">
        <div>
          <p className="eyebrow">Nội thất Smart Furniture</p>
          <h1>Góc nhỏ,<br />niềm vui lớn.</h1>
          <p>Khám phá nội thất cho không gian sống của bạn.</p>
        </div>
        <div className="scene" />
      </section>
      <ProductShelf />
    </main>
  )
}
