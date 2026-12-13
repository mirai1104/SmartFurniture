export interface ForgotPasswordRequest {
  email: string
}

export interface ResetPasswordRequest extends ForgotPasswordRequest {
  otpCode: string
  newPassword: string
}

export interface MessageResponse {
  message: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: string
  userId: number
  fullName: string
  email: string
  role: 'USER' | 'ADMIN'
}

export interface ApiError {
  code: string
  message: string
}
