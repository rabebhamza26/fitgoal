package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record AnalyticsDashboardRequest(@NotBlank @Size(max=100) String name,@NotBlank @Size(max=500) String kpis,@Size(max=1000) String sharedWith){}
