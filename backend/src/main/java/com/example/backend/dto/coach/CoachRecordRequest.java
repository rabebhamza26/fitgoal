package com.example.backend.dto.coach;

import java.util.Map;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoachRecordRequest(
		@NotBlank @Size(max = 180) String title,
		@Size(max = 2000) String summary,
		@Email @Size(max = 254) String clientEmail,
		@Size(max = 32) String status,
		Map<String, Object> details) {}
