export interface Profile {
  fullName: string | null
  phone: string | null
  addresses: string[]
  hasPassword: boolean
}

export function accountRequest<T>(userId: number, path = '', body?: object): Promise<T> {
  return authenticatedRequest(userId, '/account' + path, body, 'PUT')
}

export async function authenticatedRequest<T>(userId: number, path: string, body?: object, method = 'POST'): Promise<T> {
  const session = JSON.parse(localStorage.getItem('smartFurniture.auth') ?? 'null')
  const expired = 'Phiên đăng nhập đã thay đổi. Vui lòng đăng nhập lại.'
  if (!session?.accessToken || session.user?.userId !== userId) throw new Error(expired)
  const response = await fetch('http://localhost:8080/api/v1' + path, {
    method: body ? method : 'GET',
    headers: { Authorization: 'Bearer ' + session.accessToken, 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  }).catch(() => { throw new Error('Không thể kết nối đến máy chủ.') })
  const data = await response.json().catch(() => null)
  if (response.status === 401) throw new Error(expired)
  if (!response.ok || !data) {
    const action = path.startsWith('/orders/quote') ? 'tải hóa đơn'
      : path === '/orders' ? 'tạo đơn hàng'
      : path === '/account' && !body ? 'tải hồ sơ' : 'xử lý yêu cầu'
    throw new Error(data?.message || `Không thể ${action} (HTTP ${response.status}). Vui lòng thử lại.`)
  }
  return data
}
