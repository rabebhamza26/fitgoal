export type AdminRole = 'CLIENT' | 'COACH' | 'ADMIN'
export type AdminUserStatus = 'ACTIVE' | 'PENDING' | 'SUSPENDED' | 'REJECTED'

export interface AdminUser {
  id: number
  name: string
  email: string
  phone: string | null
  role: AdminRole
  status: AdminUserStatus
  archived: boolean
  createdAt: string
}

export interface AdminUserDetail {
  user: AdminUser
  auditHistory: Array<{
    id: number
    actorEmail: string
    action: string
    details: string | null
    occurredAt: string
  }>
}

export interface AdminUserPage {
  content: AdminUser[]
  number: number
  size: number
  totalElements: number
  totalPages: number
}

export interface AdminOverview {
  totalUsers: number
  activeUsers: number
  pendingUsers: number
  suspendedUsers: number
  activeCoaches: number
  pendingCoachRequests: number
  monthlyRegistrations: Array<{
    year: number
    month: number
    count: number
  }>
  roleDistribution: Array<{
    role: AdminRole
    count: number
  }>
  recentUsers: AdminUser[]
}
