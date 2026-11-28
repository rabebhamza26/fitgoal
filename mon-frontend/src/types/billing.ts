export interface GlobalPlan { id:number; name:string; price:number; currency:string; durationDays:number; description:string|null; content:string|null; active:boolean }
export interface DiscountCode { id:number; code:string; percentOff:number; expiresAt:string|null; active:boolean; description:string|null }
export interface GlobalSubscription { id:number; customerEmail:string; coachEmail:string|null; planId:number; status:string; startsAt:string; expiresAt:string; discountCode:string|null; cancellationReason:string|null }
export interface BillingInvoice { id:number; invoiceNumber:string; customerEmail:string; description:string; subtotal:number; taxAmount:number; total:number; currency:string; status:string; issuedAt:string; dueAt:string|null; archived:boolean; billingAddress:string|null }
export interface BillingPayment { id:number; subscriptionId:number|null; invoiceId:number|null; customerEmail:string; coachEmail:string|null; amount:number; currency:string; status:string; createdAt:string; archived:boolean; disputeNote:string|null }
export interface PaymentGateway { id:number; name:string; provider:string; currency:string; enabled:boolean }
export interface BillingStats { revenue:number; paidCount:number; pendingCount:number; failedCount:number; byMonth:Record<string,number>; byCoach:Record<string,number>; byPlan:Record<string,number>; expiringSoon:number }
