package com.example.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;

public record RegisterRequest(
		@NotBlank @Size(min = 2, max = 100) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 8, max = 64) String password,
		@NotNull AccountType role,
		@Size(max = 1000) String specialties,
		@Size(max = 2000) String credentials,
		@Size(max = 36) String inviteToken,
		@Min(13) @Max(120) Integer age,
		@DecimalMin("80") @DecimalMax("250") java.math.BigDecimal heightCm,
		@DecimalMin("25") @DecimalMax("400") java.math.BigDecimal weightKg,
		@Size(max = 1000) String goals,
		@Size(max = 30) String fitnessLevel) {

	public enum AccountType {
		CLIENT,
		COACH
	}
}
