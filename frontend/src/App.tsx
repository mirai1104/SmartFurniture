import Cart, { CartLink } from './pages/Cart'
import ProductPage from './pages/ProductPage'
import { BrowserRouter, Link, NavLink, Outlet, Route, Routes } from 'react-router'
import { useAuth } from './context/useAuth'
import { AuthProvider } from './context/AuthContext'
import ForgotPasswordPage from './pages/ForgotPasswordPage'
import HomePage from './pages/HomePage'
import DashboardPage from './pages/DashboardPage'
import CatalogPage from './pages/CatalogPage'
import ProductsPage from './pages/ProductsPage'
import PromotionsPage from './pages/PromotionsPage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import './App.css'
import AccountMenu from './AccountMenu'

function ShopLayout() {
  const { user } = useAuth()

  return (
    <>
      <header>
        <CartLink />
        {user ? <AccountMenu key={user.userId} user={user} /> : <Link className="primary" to="/login">Đăng nhập</Link>}
      </header>
      <div className="shop-layout">
        {user?.role === 'ADMIN' && (
          <nav className="owner-menu" aria-label="Quản trị cửa hàng">
            <NavLink to="/owner/dashboard">Báo cáo</NavLink>
            <NavLink to="/owner/products">Quản lý sản phẩm</NavLink>
            <NavLink to="/owner/promotions">Quản lý khuyến mãi</NavLink>
            <NavLink to="/owner/catalog">Quản lý danh mục</NavLink>
          </nav>
        )}
        <Outlet />
      </div>
    </>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <div className="shop">
          <Link className="brand" to="/">
            <svg width="36" height="36" viewBox="0 0 36 36" fill="none" stroke="currentColor" strokeWidth="2.4" aria-hidden="true">
              <path d="M7 16V11a11 11 0 0 1 22 0v5M8 28v5m20-5v5"/>
              <path d="M6 28a3 3 0 0 1-3-3v-7a4 4 0 0 1 8 0v3h14v-3a4 4 0 0 1 8 0v7a3 3 0 0 1-3 3Z"/>
            </svg>
            Smart Furniture
          </Link>
          <Routes>
            <Route element={<ShopLayout />}>
              <Route path="/products/:code" element={<ProductPage />} />
              <Route path="/cart" element={<Cart />} />
              <Route path="/" element={<HomePage />} />
              <Route path="/owner/dashboard" element={<DashboardPage />} />
              <Route path="/owner/catalog" element={<CatalogPage />} />
              <Route path="/owner/products" element={<ProductsPage />} />
              <Route path="/owner/promotions" element={<PromotionsPage />} />
            </Route>
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          </Routes>
        </div>
      </AuthProvider>
    </BrowserRouter>
  )
}
