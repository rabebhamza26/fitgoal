package com.example.backend.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateAdminUserRequest(
		@NotBlank @Size(min = 2, max = 100) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@Pattern(regexp = "^$|^[+0-9() .-]{7,20}$") String phone) {
}
