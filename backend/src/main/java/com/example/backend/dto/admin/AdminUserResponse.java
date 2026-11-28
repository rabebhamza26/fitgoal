package com.example.backend.dto.admin;

import java.time.Instant;

import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;

public record AdminUserResponse(
		Long id,
		String name,
		String email,
		String phone,
		Role role,
		UserStatus status,
		boolean archived,
		Instant createdAt) {

	public static AdminUserResponse from(User user) {
		return new AdminUserResponse(
				user.getId(),
				user.getName(),
				user.getEmail(),
				user.getPhone(),
				user.getRole(),
				user.getStatus(),
				user.isArchived(),
				user.getCreatedAt());
	}
}
