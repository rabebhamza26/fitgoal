export interface AuthUser {
  name: string
  role: 'CLIENT' | 'COACH' | 'ADMIN'
  message: string
  authenticated: boolean
  permissions?: string[]
}
