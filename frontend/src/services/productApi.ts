export interface Report {
  from: string
  to: string
  products: number
  customers: number
  orders: Record<'SUCCESS' | 'CANCELLED' | 'RETURNED' | 'PENDING', number>
  series: { label: string, amount: number }[]
  rooms: { label: string, amount: number }[]
}

export const getReport = (period: string) =>
  request<Report>('GET', '?period=' + period, undefined, 'dashboard')

export type ProductColor = { name: string, image: string }

export interface ProductInput {
  name: string
  colors: ProductColor[]
  sizes: string[]
  powers: number[]
  category: string
  rooms: string[]
  brand: string
  description: string
  material: string
  origin: string
  quantity: number
  price: number
  warrantyMonths: number
}

export interface Product extends ProductInput {
  code: string
  image: string
  id: number
  status: 'ACTIVE' | 'INACTIVE'
  createdAt: string
  updatedAt: string
}

async function request<T>(method: string, path = '', input?: FormData | ProductInput | PromotionInput | { name: string }, resource = 'products'): Promise<T> {
  const session = JSON.parse(localStorage.getItem('smartFurniture.auth') ?? 'null')
  const response = await fetch(`http://localhost:8080/api/v1/${resource}${path}`, {
    method,
    headers: {
      Authorization: `Bearer ${session?.accessToken}`,
      ...(input instanceof FormData ? {} : { 'Content-Type': 'application/json' }),
    },
    body: input instanceof FormData ? input : JSON.stringify(input),
  }).catch(() => { throw new Error('Không thể kết nối đến máy chủ.') })
  if (response.status === 401) throw new Error('Máy chủ không xác nhận được phiên đăng nhập. Vui lòng đăng nhập lại.')
  if (response.status === 404 && !path) {
    throw new Error('Không tìm thấy API ' + (resource === 'catalog' ? 'danh mục' : resource === 'promotions' ? 'khuyến mãi' : 'sản phẩm') +
      '. Vui lòng kiểm tra phiên bản backend đang chạy.')
  }
  if (response.status === 403) throw new Error('Bạn không có quyền thực hiện thao tác này.')
  const data = await response.json().catch(() => null)
  if (!response.ok || !data) throw new Error(data?.message || 'Không thể xử lý yêu cầu.')
  return data
}

export type Kind = 'CATEGORY' | 'ROOM'
export type CatalogItem = { id: number, kind: Kind, code: string, name: string }

export const listCatalog = () => request<CatalogItem[]>('GET', '', undefined, 'catalog')
export const saveItem = (kind: Kind, name: string, id?: number) =>
  request<CatalogItem>(id ? 'PUT' : 'POST', '/' + kind + (id ? '/' + id : ''), { name }, 'catalog')
export const deleteItem = (item: CatalogItem) =>
  request<CatalogItem>('DELETE', '/' + item.kind + '/' + item.id, undefined, 'catalog')

export async function uploadProductImage(file: File) {
  const data = new FormData()
  data.append('file', file)
  const result = await request<{ url: string }>('POST', '/images', data)
  return result.url
}

export const listProducts = () => request<Product[]>('GET')
export type ShopProduct = Pick<Product, 'code' | 'name' | 'image' | 'category' | 'rooms' | 'brand' | 'price'>

const storefrontUrl = 'http://localhost:8080/api/v1/products/storefront'

export type ShopProductDetail = Omit<ProductInput, keyof ShopProduct> & {
  product: ShopProduct
  inStock: boolean
}

export async function getShopProduct(code: string, signal: AbortSignal): Promise<ShopProductDetail | null> {
  const response = await fetch(storefrontUrl + '/' + encodeURIComponent(code), { signal })
  if (response.status === 404) return null
  if (!response.ok) throw new Error('Không thể tải chi tiết sản phẩm.')
  return response.json()
}

export async function listShopProducts(signal: AbortSignal): Promise<ShopProduct[]> {
  const response = await fetch(storefrontUrl, { signal })
  if (!response.ok) throw new Error('Không thể tải sản phẩm.')
  return response.json()
}
export const createProduct = (data: ProductInput) => request<Product>('POST', '', data)
export const updateProduct = (id: number, data: ProductInput) => request<Product>('PUT', '/' + id, data)
export const showProduct = (id: number) => request<Product>('PATCH', '/' + id + '/show')
export const hideProduct = (id: number) => request<Product>('PATCH', `/${id}/hide`)

export interface PromotionInput {
  code: string
  name: string
  discountPercent: number
  minimumOrder: number
  usageLimit: number
  startsOn: string
  expiresOn: string
}

export type Promotion = PromotionInput & { id: number, usedCount: number }
export const listPromotions = () => request<Promotion[]>('GET', '', undefined, 'promotions')
export const savePromotion = (data: PromotionInput, id?: number) =>
  request<Promotion>(id ? 'PUT' : 'POST', id ? '/' + id : '', data, 'promotions')
export const deletePromotion = (id: number) => request<Promotion>('DELETE', '/' + id, undefined, 'promotions')
