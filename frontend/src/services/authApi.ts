import type {
  ApiError, AuthResponse, LoginRequest, MessageResponse,
} from '../types/auth'

async function postAuth(path: string, body: object, fallback: string) {
  const response = await fetch(`http://localhost:8080/api/v1/auth/${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  }).catch(() => {
    throw new Error('Không thể kết nối đến máy chủ. Vui lòng thử lại.')
  })

  const data = await response.json().catch(() => null)
  if (!response.ok) {
    const error: ApiError | null = data
    if (!error?.message && path === 'register/request-otp' && [401, 404].includes(response.status)) {
      throw new Error(`Không thể truy cập API lấy mã (HTTP ${response.status}). Hãy kiểm tra phiên bản backend đang chạy.`)
    }
    throw new Error(error?.message || fallback)
  }
  return data
}

async function requestSession(path: string, body: object): Promise<AuthResponse> {
  const data = await postAuth(path, body, 'Đăng nhập thất bại. Vui lòng thử lại.')
  if (!data?.accessToken || !data.email || !data.userId) {
    throw new Error('Phản hồi từ máy chủ không hợp lệ.')
  }
  return data
}

export function login(credentials: LoginRequest) {
  return requestSession('login', credentials)
}

async function messageRequest(path: string, body: object): Promise<MessageResponse> {
  const data = await postAuth(path, body, 'Không thể xử lý yêu cầu. Vui lòng thử lại.')
  if (typeof data?.message !== 'string' || !data.message.trim()) {
    throw new Error('Phản hồi từ máy chủ không hợp lệ.')
  }
  return data
}

export function forgotPassword(email: string) {
  return messageRequest('forgot-password', { email })
}

export function resetPassword(email: string, otpCode: string, newPassword: string) {
  return messageRequest('reset-password', { email, otpCode, newPassword })
}

export function requestRegistrationOtp(email: string, username: string) {
  return messageRequest('register/request-otp', { email, username })
}

export async function verifyRegistrationOtp(email: string, otpCode: string): Promise<string> {
  const data = await postAuth('register/verify-otp', { email, otpCode }, 'Không thể xác nhận mã OTP.')
  if (!data?.registrationToken) throw new Error('Phản hồi từ máy chủ không hợp lệ.')
  return data.registrationToken
}

export function register(email: string, registrationToken: string, password: string, confirmPassword: string) {
  return messageRequest('register', { email, registrationToken, password, confirmPassword })
}
