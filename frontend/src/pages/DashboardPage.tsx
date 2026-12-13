import { useEffect, useState } from 'react'
import { Link, Navigate } from 'react-router'
import { useAuth } from '../context/useAuth'
import { getReport, type Report } from '../services/productApi'
import './DashboardPage.css'

const periods = { TODAY: 'Hôm nay', WEEK: '7 ngày', MONTH: '30 ngày', YEAR: 'Năm nay' }
type Range = keyof typeof periods
const outcomes = [
  ['SUCCESS', 'Thành công', '#287461'],
  ['CANCELLED', 'Đã hủy', '#c46350'],
  ['RETURNED', 'Hoàn hàng', '#e5ad48'],
  ['PENDING', 'Đang xử lý', '#a9b7bc'],
] as const
const money = (value: number) => value.toLocaleString('vi-VN') + ' ₫'
const date = (s: string) => s.split('-').reverse().join('/')

function sample(range: Range): Report {
  const to = new Date().toLocaleDateString('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' })
  const start = new Date(to)
  const size = { TODAY: 24, WEEK: 7, MONTH: 30, YEAR: start.getUTCMonth() + 1 }[range]
  if (range === 'YEAR') start.setUTCMonth(0, 1)
  if (range === 'WEEK' || range === 'MONTH') start.setUTCDate(start.getUTCDate() - size + 1)
  const factor = { TODAY: 1, WEEK: 7, MONTH: 30, YEAR: 180 }[range]
  const series = Array.from({ length: size }, (_, i) => {
    const day = new Date(start.getTime() + i * 86400000)
    const label = range === 'TODAY' ? i + 'h' : range === 'YEAR' ? 'T' + (i + 1)
      : date(day.toISOString().slice(0, 10)).slice(0, 5)
    return { label, amount: range === 'TODAY' && (i < 7 || i > 21) ? 0
      : Math.round((12 + i * 17 % 23) * factor / size) * 1000000 }
  })
  const total = series.reduce((sum, item) => sum + item.amount, 0)
  return {
    from: start.toISOString().slice(0, 10), to, series, products: 146, customers: 9 * factor,
    orders: { SUCCESS: 16 * factor, CANCELLED: 2 * factor, RETURNED: factor, PENDING: factor },
    rooms: ['Phòng khách', 'Phòng ngủ', 'Phòng ăn', 'Phòng làm việc'].map((label, i) =>
      ({ label, amount: total * [42, 29, 18, 11][i] / 100 })),
  }
}

function Charts({ report, range }: { report: Report, range: Range }) {
  const { series, rooms, orders } = report
  const total = series.reduce((sum, item) => sum + item.amount, 0)
  const count = Object.values(orders).reduce((a, b) => a + b, 0)
  const peak = Math.max(1, ...series.map(item => item.amount))
  const [selected, select] = useState(series.findIndex(item => item.amount === peak))
  const point = series[selected]
  const slices = outcomes.map(([key, , color], i) => {
    const start = outcomes.slice(0, i).reduce((sum, [k]) => sum + orders[k], 0)
    return color + ' ' + start / count * 100 + '% ' + (start + orders[key]) / count * 100 + '%'
  })
  return <>
    <div className="db-summary">
      <div>Doanh thu<strong>{money(total)}</strong></div>
      <div>Đơn hàng<strong>{count.toLocaleString('vi-VN')}</strong></div>
      <div>Khách hàng mới<strong>{report.customers.toLocaleString('vi-VN')}</strong></div>
      <Link to="/owner/products">Sản phẩm đang bán ↗<strong>{report.products}</strong></Link>
    </div>
    <section>
      <div className="db-line"><h2>Doanh thu theo {range === 'TODAY' ? 'giờ' : range === 'YEAR' ? 'tháng' : 'ngày'}</h2>
        <b>{point ? point.label + ' · ' + money(point.amount) : 'Chưa có doanh thu trong kỳ'}</b>
      </div>
      <div className="db-scroll"><div className="db-plot" style={{ minWidth: series.length * 24 }}>
        <div className="db-axis">{[1, .75, .5, .25, 0].map(n => <span key={n}>
          {total ? (peak * n).toLocaleString('vi-VN', { notation: 'compact', maximumFractionDigits: 2 }) : n ? '' : '0'}
        </span>)}</div>
        {series.map(({ label, amount }, i) =>
          <button key={label} aria-label={label + ' ' + money(amount)} aria-pressed={selected === i}
            onFocus={() => select(i)} onMouseEnter={() => select(i)} onClick={() => select(i)}>
            <i style={{ height: amount / peak * 100 + '%' }} />
            <span>{series.length <= 12 || i % 3 === 0 ? label : ''}</span>
          </button>)}
      </div></div>
    </section>
    <div className="db-pair">
      <section><h2>Doanh thu theo phòng</h2>
        {rooms.length && total ? rooms.map(({ label, amount }) =>
          <div className="db-room" key={label}>
            <div className="db-line"><span>{label}</span><b>{money(amount)}</b></div>
            <div><i style={{ width: amount / rooms[0].amount * 100 + '%' }} /></div>
          </div>) : <p>Chưa có doanh thu để so sánh các phòng.</p>}
      </section>
      <section><h2>Trạng thái đơn hàng</h2>
        <div className="db-status">
          <div className="db-ring" style={{ background: count ? 'conic-gradient(' + slices.join(',') + ')' : '#e6ece9' }}>
            <div><strong>{count}</strong>đơn hàng</div>
          </div>
          <div>{outcomes.map(([key, label, color]) =>
            <div className="db-key" key={key}><i style={{ background: color }} />{label}
              <span>{orders[key]}</span><b>{count ? (orders[key] / count).toLocaleString('vi-VN', { style: 'percent', maximumFractionDigits: 1 }) : '—'}</b>
            </div>)}</div>
        </div>
      </section>
    </div>
    <p>Doanh thu tính theo ngày đặt của đơn thành công. Tỷ lệ tính trên tất cả đơn trong kỳ. Sản phẩm đang bán là số mẫu đang hoạt động hiện tại.</p>
  </>
}

function Results({ range, demo }: { range: Range, demo: boolean }) {
  const [report, setReport] = useState<Report | null>(() => demo ? sample(range) : null)
  const [error, setError] = useState('')
  const [attempt, retry] = useState(0)
  useEffect(() => {
    if (demo) return
    let active = true
    getReport(range).then(data => { if (active) setReport(data) })
      .catch(e => { if (active) setError(e.message) })
    return () => { active = false }
  }, [range, demo, attempt])
  if (error) return <p role="alert">{error} <button onClick={() => { setError(''); retry(attempt + 1) }}>Thử lại</button></p>
  if (!report) return <p role="status">Đang tải báo cáo…</p>
  return <>
    <p>{demo && <mark>Dữ liệu mẫu</mark>} {date(report.from)} {report.from !== report.to && '– ' + date(report.to)}</p>
    <Charts report={report} range={range} />
  </>
}

export default function DashboardPage() {
  const { user } = useAuth()
  const [range, setRange] = useState<Range>('WEEK')
  const [demo, setDemo] = useState(false)
  if (user?.role !== 'ADMIN') return <Navigate to={user ? '/' : '/login'} replace />
  return (
    <main className="dashboard">
      <div className="db-line"><h1>Báo cáo kinh doanh</h1>
        <div className="db-filter">{(Object.keys(periods) as Range[]).map(k =>
          <button key={k} aria-pressed={range === k} onClick={() => setRange(k)}>{periods[k]}</button>)}</div>
      </div>
      <button className="db-demo" onClick={() => setDemo(!demo)}>{demo ? 'Quay lại dữ liệu thật' : 'Xem dữ liệu mẫu'}</button>
      <Results key={range + demo} range={range} demo={demo} />
    </main>
  )
}
