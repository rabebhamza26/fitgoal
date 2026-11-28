package com.example.backend.dto.admin;

import com.example.backend.entity.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateAdminUserRequest(
		@NotBlank @Size(min = 2, max = 100) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@Pattern(regexp = "^$|^[+0-9() .-]{7,20}$") String phone,
		@NotBlank @Size(min = 8, max = 64) String password,
		@NotNull Role role) {
}
