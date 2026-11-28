package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record AiProfileRequest(@NotBlank @Size(max=80) String name,@Min(1) @Max(1000000) int requestsPerDay,@Min(1) @Max(32000) int maxTokens,Long modelId,@Size(max=700) String features){}
