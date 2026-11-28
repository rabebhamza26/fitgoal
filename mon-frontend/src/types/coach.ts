export type CoachResource =
  | 'clients' | 'invitations' | 'exercises' | 'sessions' | 'programs' | 'assignments'
  | 'metrics' | 'offers' | 'subscriptions' | 'conversations' | 'messages' | 'ai-suggestions' | 'reports'

export interface CoachProfile {
  id: number
  name: string
  email: string
  phone: string | null
  specialties: string | null
  credentials: string | null
  status: string
  createdAt: string
}

export interface CoachSummary {
  clients: number
  programs: number
  assignments: number
  unreadMessages: number
  activeSubscriptions: number
  reports: number
  estimatedMonthlyRevenue: number
  retentionRate: number
  attendanceRate: number
}

export interface CoachClientOption {
  id: number
  name: string
  email: string
}

export interface CoachRecord {
  id: number
  resource: CoachResource
  clientEmail: string | null
  title: string
  summary: string | null
  status: string
  details: Record<string, unknown>
  createdAt: string
  updatedAt: string
}

export interface CoachField {
  key: string
  label: string
  type?: 'text' | 'email' | 'tel' | 'number' | 'date' | 'url' | 'textarea' | 'select'
  options?: string[]
  required?: boolean
  placeholder?: string
}

export interface CoachSection {
  id: CoachResource
  label: string
  shortLabel: string
  description: string
  fields: CoachField[]
  supportsClient?: boolean
  duplicable?: boolean
}
