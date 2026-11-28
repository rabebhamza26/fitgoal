package com.example.backend.dto.client;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientAiRequest(
		@Email @Size(max = 254) String coachEmail,
		@Size(max = 40) String conversationId,
		@NotBlank @Size(max = 3000) String prompt,
		@Size(max = 1000) String goal,
		@Size(max = 2000) String context) {}
