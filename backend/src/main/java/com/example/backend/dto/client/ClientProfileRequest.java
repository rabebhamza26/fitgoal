package com.example.backend.dto.client;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientProfileRequest(
		@NotBlank @Size(min = 2, max = 100) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@Size(max = 20) String phone,
		@Min(13) @Max(120) Integer age,
		@DecimalMin("80") @DecimalMax("250") BigDecimal heightCm,
		@DecimalMin("25") @DecimalMax("400") BigDecimal weightKg,
		@Size(max = 1000) String goals,
		@Size(max = 30) String fitnessLevel,
		@Size(max = 1000) String photoUrl,
		@Size(max = 1000) String notificationPreferences) {}
