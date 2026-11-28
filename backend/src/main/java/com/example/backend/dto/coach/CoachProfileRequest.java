package com.example.backend.dto.coach;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoachProfileRequest(
		@NotBlank @Size(min = 2, max = 100) String name,
		@Size(max = 20) String phone,
		@Size(max = 1000) String specialties,
		@Size(max = 2000) String credentials) {}
