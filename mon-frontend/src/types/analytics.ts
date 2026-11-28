export interface AnalyticsOverview {
 period:string; from:string; to:string; totalUsers:number; activeUsers:number; newUsers:number; userChange:number; revenue:number; previousRevenue:number; revenueChange:number; paidPayments:number; activeSubscriptions:number; conversionRate:number; retentionRate:number; attendanceRate:string; registrationsByMonth:Record<string,number>; revenueByMonth:Record<string,number>; activityByMonth:Record<string,number>
}
export interface AnalyticsDashboard { id:number; name:string; kpis:string; sharedWith:string|null; updatedAt:string }
export interface AnalyticsSchedule { id:number; name:string; email:string; frequency:string; metrics:string; enabled:boolean; nextRunAt:string; lastRunAt:string|null }
export interface AnalyticsAlert { id:number; name:string; metric:string; comparison:string; threshold:number; recipient:string; enabled:boolean; lastTriggeredAt:string|null }
export interface CoachRanking { coachEmail:string; revenue:number; clientCount:number; paymentCount:number }
