export type ModerationType = 'PROGRAM' | 'MESSAGE' | 'REVIEW'
export type ModerationStatus = 'PENDING' | 'RESOLVED' | 'REJECTED'
export type ModerationSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export interface ModerationReport {
  id: number; contentType: ModerationType; contentTitle: string; contentBody: string; contentAuthor: string | null
  reason: string; category: string; severity: ModerationSeverity; status: ModerationStatus; visibility: 'VISIBLE' | 'HIDDEN' | 'IN_REVIEW'
  assignedTo: string | null; internalNote: string | null; decision: string | null; reportedBy: string; createdAt: string; updatedAt: string
}
export interface ModerationTerm { id: number; kind: 'CATEGORY' | 'RULE'; value: string; description: string | null; createdAt: string }
export interface ModerationAction { id: number; reportId: number; adminEmail: string; action: string; details: string | null; occurredAt: string }
export interface ModerationStats { total: number; pending: number; byType: Record<string, number>; byMonth: Record<string, number> }
