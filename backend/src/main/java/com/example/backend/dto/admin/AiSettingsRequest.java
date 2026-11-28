package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record AiSettingsRequest(boolean enabled,boolean recommendationsEnabled,boolean chatbotEnabled,boolean coachGenerationEnabled,@Min(1) @Max(1000000) int requestsPerDay,@Min(1) @Max(32000) int maxTokensPerResponse,@Size(max=1000) String contentFilter,Long activeModelId,Long economyProfileId){}
