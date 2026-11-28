package com.example.backend.dto.coach;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoachAiGenerationRequest(
		@Email @Size(max = 254) String clientEmail,
		@NotBlank @Size(max = 40) String contentType,
		@Size(max = 1000) String goal,
		@Size(max = 40) String level,
		@Size(max = 2000) String constraints) {}
