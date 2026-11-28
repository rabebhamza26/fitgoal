export interface AiModel { id:number; name:string; providerType:'EXTERNAL'|'INTERNAL'; modelCode:string; endpointUrl:string|null; enabled:boolean; costPerThousandTokens:number; keyConfigured:boolean; maskedKey:string|null }
export interface AiSettings { enabled:boolean; recommendationsEnabled:boolean; chatbotEnabled:boolean; coachGenerationEnabled:boolean; requestsPerDay:number; maxTokensPerResponse:number; contentFilter:string; activeModelId:number|null; economyProfileId:number|null; economyMode:boolean }
export interface AiProfile { id:number; name:string; requestsPerDay:number; maxTokens:number; modelId:number|null; features:string|null }
export interface AiRule { id:number; name:string; ruleType:string; ruleValue:string; enabled:boolean }
export interface AiCostAlert { id:number; email:string; monthlyLimit:number; enabled:boolean; notifiedAt:string|null }
export interface AiUsageLog { id:number; modelId:number|null; feature:string; requests:number; tokens:number; estimatedCost:number; outcome:string; createdAt:string }
export interface AiHistory { id:number; actor:string; action:string; details:string|null; createdAt:string }
export interface AiStats { requestsToday:number; tokensToday:number; costToday:number; monthlyCost:number; quota:number; economyMode:boolean; requestsByDay:Record<string,number>; costByDay:Record<string,number> }
