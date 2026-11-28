package com.example.backend.dto.admin;

import com.example.backend.entity.UserStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateUserStatusRequest(
		@NotNull UserStatus status,
		@Size(max = 450) String reason) {
}
