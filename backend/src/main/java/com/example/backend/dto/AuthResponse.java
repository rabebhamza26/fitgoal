package com.example.backend.dto;


import java.util.List;

public record AuthResponse(String message, String name, String role, boolean authenticated, List<String> permissions) {
	public AuthResponse(String message, String name, String role, boolean authenticated) {
		this(message, name, role, authenticated, List.of());
	}
	public AuthResponse(String message, String name, String role) {
		this(message, name, role, true, List.of());
	}
}
