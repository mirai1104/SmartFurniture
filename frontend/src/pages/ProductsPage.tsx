import { searchKey } from '../searchKey'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, Navigate } from 'react-router'
import { useAuth } from '../context/useAuth'
import {
  uploadProductImage, listCatalog, type CatalogItem, createProduct, hideProduct, showProduct, listProducts, updateProduct, type Product, type ProductColor, type ProductInput,
} from '../services/productApi'
import './ProductsPage.css'

const labels = {
  code: 'Mã sản phẩm', name: 'Tên sản phẩm', image: 'Ảnh', category: 'Loại sản phẩm',
  rooms: 'Không gian', brand: 'Thương hiệu', description: 'Mô tả', material: 'Chất liệu',
  origin: 'Xuất xứ', quantity: 'Số lượng', price: 'Giá bán', warrantyMonths: 'Bảo hành (tháng)',
}

function isLamp(category: string) {
  return /^đèn( |$)/iu.test(category.trim())
}

type DraftColor = ProductColor & { file?: File }

function LocalImage({ file }: { file: File }) {
  const [src, setSrc] = useState('')
  useEffect(() => {
    const url = URL.createObjectURL(file)
    setSrc(url)
    return () => URL.revokeObjectURL(url)
  }, [file])
  return src ? <img src={src} alt={file.name} /> : null
}

function ImagePreview({ url }: { url: string }) {
  const [failed, setFailed] = useState(false)
  if (!url) return <span className="preview-placeholder">Xem trước</span>
  if (failed || !/^https?:\/\//.test(url)) return <span className="preview-error">Không tải được ảnh</span>
  return <img src={url} alt="Ảnh xem trước" referrerPolicy="no-referrer" onError={() => setFailed(true)} />
}

const fields = Object.keys(labels) as (keyof typeof labels)[]
const formFields = fields.filter(key => key !== 'code' && key !== 'image' && key !== 'rooms')

const emptyFilters = { query: '', category: '', room: '', status: '' }
const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 2 })
const date = (value: string) => new Date(value).toLocaleString('vi-VN')

export default function ProductsPage() {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (user.role !== 'ADMIN') return <Navigate to="/" replace />
  return <ProductManager />
}

function ProductManager() {
  const [catalog, setCatalog] = useState<CatalogItem[]>([])
  const [products, setProducts] = useState<Product[]>([])
  const [editor, setEditor] = useState<Product | 'new' | null>(null)
  const [loading, setLoading] = useState(true)
  const hideDialog = useRef<HTMLDialogElement>(null)
  const [pendingHide, setPendingHide] = useState<Product | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [filters, setFilters] = useState(emptyFilters)
  const categories = catalog.filter(item => item.kind === 'CATEGORY')
  const rooms = catalog.filter(item => item.kind === 'ROOM')
  const query = searchKey(filters.query)
  const visible = products.filter(product =>
    (!filters.category || product.category === filters.category) &&
    (!filters.room || product.rooms.includes(filters.room)) &&
    (!filters.status || product.status === filters.status) &&
    (!query || [product.code, product.name, product.brand].some(value => searchKey(value).includes(query)))
  )
  const [category, setCategory] = useState('')
  const [options, setOptions] = useState<string[]>([])
  const [colors, setColors] = useState<DraftColor[]>([])
  const lamp = isLamp(category)
  const optionLabel = lamp ? 'Công suất (W)' : 'Kích thước'
  const editing = editor === 'new' ? null : editor

  useEffect(() => {
    let current = true
    Promise.all([listProducts(), listCatalog()])
      .then(([rows, items]) => {
        if (current) {
          setProducts(rows)
          setCatalog(items)
        }
      })
      .catch(err => { if (current) setError(err.message) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [])

  function open(next: typeof editor) {
    const product = next === 'new' ? null : next
    setCategory(product?.category ?? '')
    const values = product && isLamp(product.category) ? product.powers.map(String) : product?.sizes
    setOptions(values?.length ? values : [''])
    setColors(product?.colors.length ? product.colors : [{ name: '', image: product?.image ?? '' }])
    setEditor(next)
    setMessage('')
    setError('')
  }

  function changeCategory(next: string) {
    if (lamp !== isLamp(next)) {
      if (options.some(item => item.trim()) &&
        !window.confirm('Đổi nhóm sản phẩm sẽ xóa các giá trị ' + optionLabel.toLowerCase() + ' đã nhập. Tiếp tục?')) return
      setOptions([''])
    }
    setCategory(next)
    setError('')
  }

  function changeColor(index: number, patch: Partial<DraftColor>) {
    setColors(rows => rows.map((row, i) => i === index ? { ...row, ...patch } : row))
  }

  function chooseFile(index: number, file?: File) {
    if (!file) return
    if (!['image/jpeg', 'image/png'].includes(file.type) || !file.size || file.size > 5 * 1024 * 1024) {
      setError('Hãy chọn ảnh JPG hoặc PNG, tối đa 5 MB.')
      return
    }
    setError('')
    changeColor(index, { file })
  }

  async function save(action: () => Promise<Product>, confirmation: string) {
    setBusy(true)
    setError('')
    setMessage('')
    try {
      const saved = await action()
      setProducts(rows => rows.some(row => row.id === saved.id)
        ? rows.map(row => row.id === saved.id ? saved : row)
        : [saved, ...rows])
      setEditor(null)
      setMessage(confirmation)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể lưu sản phẩm.')
    } finally {
      setBusy(false)
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const value = (key: keyof ProductInput) => String(form.get(key) ?? '').trim()
    const cleanColors = colors.map(c => ({ name: c.name.trim().normalize(), image: c.image.trim() }))
    const values = options.map(v => v.trim().normalize())
    if (formFields.some(key => !value(key)) || values.includes('') || cleanColors.some((c, i) => !c.name || (!colors[i].file && !c.image))) {
      setError('Vui lòng điền đầy đủ thông tin sản phẩm.')
      return
    }
    if (new Set(cleanColors.map(c => c.name.toLowerCase())).size !== colors.length) {
      setError('Tên màu không được trùng nhau.')
      return
    }
    if (new Set(values.map(v => lamp ? Number(v) : v.toLowerCase())).size !== values.length) {
      setError(optionLabel + ' không được trùng nhau.')
      return
    }
    const selectedRooms = form.getAll('rooms').map(String)
    if (!selectedRooms.length) {
      setError('Vui lòng chọn ít nhất một không gian.')
      return
    }
    const input: ProductInput = {
      name: value('name'), category, colors: cleanColors,
      sizes: lamp ? [] : values, powers: lamp ? values.map(Number) : [],
      rooms: selectedRooms, brand: value('brand'), description: value('description'),
      material: value('material'), origin: value('origin'), quantity: Number(value('quantity')),
      price: Number(value('price')), warrantyMonths: Number(value('warrantyMonths')),
    }
    void save(async () => {
      for (const [index, color] of colors.entries()) {
        if (color.file) input.colors[index].image = await uploadProductImage(color.file)
      }
      return editing ? updateProduct(editing.id, input) : createProduct(input)
    }, editing ? 'Cập nhật sản phẩm thành công.' : 'Thêm sản phẩm thành công.')
  }

  return (
    <main className="products">
      <div className="product-title">
        <h1>{editor ? editing ? 'Cập nhật sản phẩm' : 'Thêm sản phẩm' : 'Quản lý sản phẩm'}</h1>
        {!editor && <button className="primary" disabled={busy || loading}
          onClick={() => open('new')}>Thêm sản phẩm</button>}
      </div>
      {!editor && !loading && <section className="product-filters" aria-label="Tìm kiếm và lọc sản phẩm">
        <label>Tìm kiếm
          <input type="search" placeholder="Mã, tên hoặc thương hiệu" value={filters.query}
            onChange={e => setFilters({ ...filters, query: e.target.value })} />
        </label>
        <label>Loại sản phẩm
          <select value={filters.category} onChange={e => setFilters({ ...filters, category: e.target.value })}>
            <option value="">Tất cả loại</option>
            {categories.map(item => <option key={item.id}>{item.name}</option>)}
          </select>
        </label>
        <label>Không gian
          <select value={filters.room} onChange={e => setFilters({ ...filters, room: e.target.value })}>
            <option value="">Tất cả không gian</option>
            {rooms.map(item => <option key={item.id}>{item.name}</option>)}
          </select>
        </label>
        <label>Trạng thái kinh doanh
          <select value={filters.status} onChange={e => setFilters({ ...filters, status: e.target.value })}>
            <option value="">Tất cả trạng thái</option>
            <option value="ACTIVE">Đang kinh doanh</option>
            <option value="INACTIVE">Ngừng kinh doanh</option>
          </select>
        </label>
        <button onClick={() => setFilters(emptyFilters)}>Xóa bộ lọc</button>
        <span aria-live="polite">Hiển thị {visible.length} / {products.length} sản phẩm</span>
      </section>}
      <dialog ref={hideDialog} className="hide-product" aria-labelledby="hide-title"
        aria-describedby="hide-detail" onClose={() => setPendingHide(null)}>
        <h2 id="hide-title">Ẩn sản phẩm?</h2>
        <p id="hide-detail"><strong>{pendingHide?.name} ({pendingHide?.code})</strong> sẽ ngừng hiển thị trên cửa hàng.
          Bạn có thể chọn “Hiện lại” bất cứ lúc nào.</p>
        <div className="product-actions">
          <button type="button" onClick={() => hideDialog.current?.close()}>Hủy</button>
          <button type="button" className="primary" disabled={busy || !pendingHide} onClick={() => {
            if (!pendingHide) return
            hideDialog.current?.close()
            void save(() => hideProduct(pendingHide.id), 'Đã ẩn sản phẩm ' + pendingHide.code + '.')
          }}>Xác nhận</button>
        </div>
      </dialog>
      {message && <p role="status">{message}</p>}
      {!editor && error && <p role="alert">{error}</p>}
      {loading ? <p>Đang tải sản phẩm…</p> : editor ? (
        <form onSubmit={submit}>
          {(!catalog.some(i => i.kind === 'CATEGORY') || !catalog.some(i => i.kind === 'ROOM')) &&
            <p className="wide">Hãy thêm loại sản phẩm và không gian trong <Link to="/owner/catalog"><u>Quản lý danh mục</u></Link> trước khi lưu.</p>}
          <label>Mã sản phẩm<input readOnly value={editing?.code ?? 'Tự động tạo'} /></label>
          {formFields.map(key => {
            const numeric = ['quantity', 'price', 'warrantyMonths'].includes(key)
            const options = key === 'brand'
            const limit = ['name', 'material'].includes(key) ? 255 : 120
            return <label key={key} className={key === 'description' ? 'wide' : ''}>
              {labels[key]}{key === 'price' ? ' (₫)' : ''}
              {key === 'description'
                ? <textarea name={key} required maxLength={4000} defaultValue={editing?.description} />
                : key === 'category' ? <select required name={key} value={category}
                    onChange={e => changeCategory(e.target.value)}>
                    <option value="" disabled>Chọn {labels[key].toLowerCase()}</option>
                    {categories.map(item =>
                      <option key={item.id} value={item.name}>{item.name}</option>)}
                  </select>
                : <input name={key} required defaultValue={editing?.[key]} 
                    type={numeric ? 'number' : 'text'}
                    maxLength={numeric ? undefined : limit} list={options ? key : undefined}
                    min={key === 'price' ? 0.01 : numeric ? 0 : undefined}
                    max={key === 'price' ? 9999999999999.99 : numeric ? 2147483647 : undefined}
                    step={key === 'price' ? 0.01 : numeric ? 1 : undefined} />}
              {options && <datalist id={key}>
                {[...new Set(products.map(p => p[key]))].map(item => <option key={item} value={item} />)}
              </datalist>}
            </label>
          })}
          <fieldset className="wide product-options">
            <legend>Không gian (chọn một hoặc nhiều)</legend>
            <div className="room-choices">
              {rooms.map(item => <label key={item.id}>
                <input type="checkbox" name="rooms" value={item.name}
                  defaultChecked={editing?.rooms.includes(item.name)} />
                {item.name}
              </label>)}
            </div>
          </fieldset>
          {category && <fieldset className="wide product-options">
            <legend>{optionLabel}</legend>
            {options.map((item, i) => <div className="option-line" key={i}>
              <input required aria-label={optionLabel + ' ' + (i + 1)} value={item}
                placeholder={lamp ? 'Ví dụ 12' : 'Ví dụ 120 × 60 cm'}
                type={lamp ? 'number' : 'text'} maxLength={120}
                min={lamp ? 0.001 : undefined} max={lamp ? 99999999.999 : undefined} step={lamp ? 0.001 : undefined}
                onChange={e => setOptions(options.map((v, index) => index === i ? e.target.value : v))} />
              {lamp && <span>W</span>}
              <button type="button" disabled={options.length === 1}
                onClick={() => setOptions(options.filter((_, index) => index !== i))}>Xóa</button>
            </div>)}
            <button type="button" className="add-option" onClick={() => setOptions([...options, ''])}>
              + Thêm {lamp ? 'công suất' : 'kích thước'}
            </button>
          </fieldset>}
          <fieldset disabled={busy} className="wide product-options">
            <legend>Màu sắc và ảnh sản phẩm</legend>
            <p>Dán URL hoặc chọn ảnh JPG, PNG tối đa 5 MB. Ảnh đầu tiên là ảnh đại diện.</p>
            {colors.map((color, i) => <div className="color-line" key={i}>
              <label>Màu sắc {i + 1}
                <input required maxLength={120} value={color.name} placeholder="Ví dụ Nâu"
                  onChange={e => changeColor(i, { name: e.target.value })} />
              </label>
              <div className="image-source">
                {color.file ? <div className="file-choice">
                  <strong>{color.file.name}</strong>
                  <button type="button" onClick={() => changeColor(i, { file: undefined })}>Dùng URL</button>
                </div> : <label>URL ảnh {i + 1}
                  <input required type="url" pattern="https?://.+" maxLength={2048}
                    placeholder="https://…" value={color.image}
                    onChange={e => changeColor(i, { image: e.target.value })} />
                </label>}
                <label className="pick-image">
                  <input type="file" accept="image/jpeg,image/png" aria-label={'Chọn ảnh từ máy ' + (i + 1)}
                    onChange={e => { chooseFile(i, e.target.files?.[0]); e.target.value = '' }} />
                  {color.file ? 'Đổi ảnh' : 'Chọn ảnh từ máy'}
                </label>
              </div>
              {color.file ? <LocalImage file={color.file} /> : <ImagePreview key={color.image} url={color.image.trim()} />}
              <button type="button" disabled={colors.length === 1}
                onClick={() => setColors(colors.filter((_, index) => index !== i))}>Xóa</button>
            </div>)}
            <button type="button" className="add-option"
              onClick={() => setColors([...colors, { name: '', image: '' }])}>+ Thêm màu sắc</button>
          </fieldset>
          {error && <div className="wide" role="alert">{error}</div>}
          <div className="wide product-actions">
            <button type="button" disabled={busy} onClick={() => open(null)}>Hủy</button>
            <button className="primary" disabled={busy}>{busy ? 'Đang lưu…' : editing ? 'Cập nhật' : 'Thêm'}</button>
          </div>
        </form>
      ) : visible.length ? (
        <div className="product-table" tabIndex={0}>
          <table aria-label="Danh sách sản phẩm">
            <thead><tr>
              {fields.map(key => <th key={key}>{labels[key]}</th>)}
              <th>Màu sắc</th><th>Kích thước / Công suất</th>
              <th>Trạng thái kinh doanh</th><th>Ngày tạo</th><th>Ngày cập nhật</th><th>Thao tác</th>
            </tr></thead>
            <tbody>{visible.map(p => <tr key={p.id}>
              {fields.map(key => <td key={key}>{key === 'image'
                ? <img src={p.image} alt={p.name} loading="lazy" referrerPolicy="no-referrer" />
                : key === 'rooms' ? p.rooms.join(', ') : key === 'price' ? money.format(p.price) : p[key]}</td>)}
              <td>{p.colors.map(c => c.name).join(', ') || '—'}</td>
              <td>{(p.powers.length ? p.powers.map(w => w + ' W') : p.sizes).join(', ') || '—'}</td>
              <td><span className={p.status}>{p.status === 'ACTIVE' ? 'Đang kinh doanh' : 'Ngừng kinh doanh'}</span></td>
              <td>{date(p.createdAt)}</td><td>{date(p.updatedAt)}</td>
              <td><div className="product-actions">
                <button disabled={busy} onClick={() => open(p)}>Cập nhật</button>
                {p.status === 'ACTIVE'
                  ? <button disabled={busy} aria-haspopup="dialog" onClick={() => {
                      setPendingHide(p)
                      hideDialog.current?.showModal()
                    }}>Ẩn</button>
                  : <button disabled={busy} onClick={() => save(() => showProduct(p.id),
                      'Đã hiện lại sản phẩm ' + p.code + '.')}>Hiện lại</button>}
              </div></td>
            </tr>)}</tbody>
          </table>
        </div>
      ) : !error && <p>{products.length ? 'Không tìm thấy sản phẩm phù hợp.' : 'Chưa có sản phẩm nào.'}</p>}
    </main>
  )
}
