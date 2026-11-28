package com.example.backend.dto.client;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientPasswordRequest(
		@NotBlank @Size(max = 64) String currentPassword,
		@NotBlank @Size(min = 8, max = 64) String newPassword) {}
