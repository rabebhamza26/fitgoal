package com.example.backend.dto.client;

import java.util.Map;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientRecordRequest(
		@NotBlank @Size(max = 180) String title,
		@Size(max = 2000) String summary,
		@Email @Size(max = 254) String coachEmail,
		Long linkedRecordId,
		@Size(max = 32) String status,
		Map<String, Object> details) {}
