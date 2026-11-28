package com.example.backend.controller;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.dto.AuthResponse;
import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.RegisterRequest;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.service.AuthService;
import com.example.backend.service.AccessControlService;
import com.example.backend.token.JwtAuthenticationFilter;
import com.example.backend.token.JwtService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final AccessControlService accessControlService;
	private final JwtService jwtService;
	private final boolean secureCookie;
	private final long rememberMeExpirationMillis;

	public AuthController(
			AuthService authService,
			AccessControlService accessControlService,
			JwtService jwtService,
			@Value("${application.security.jwt.cookie-secure:false}") boolean secureCookie,
			@Value("${application.security.jwt.remember-me-expiration:604800000}") long rememberMeExpirationMillis) {
		this.authService = authService;
		this.accessControlService = accessControlService;
		this.jwtService = jwtService;
		this.secureCookie = secureCookie;
		this.rememberMeExpirationMillis = rememberMeExpirationMillis;
	}

	@PostMapping("/register")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		User user = authService.register(request);
		return ResponseEntity.ok(new AuthResponse(
				"Compte créé avec succès. Vous pouvez maintenant vous connecter.",
				user.getName(),
				user.getRole().name(), false));
	}

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		User user = authService.authenticate(request);
		String token = jwtService.issueToken(user, request.rememberMe());
		ResponseCookie.ResponseCookieBuilder cookie = ResponseCookie
				.from(JwtAuthenticationFilter.COOKIE_NAME, token)
				.httpOnly(true)
				.secure(secureCookie)
				.sameSite("Strict")
				.path("/api");

		if (request.rememberMe()) {
			cookie.maxAge(Duration.ofMillis(rememberMeExpirationMillis));
		}

		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, cookie.build().toString())
				.body(new AuthResponse("Connexion réussie.", user.getName(), user.getRole().name(), true));
	}

	@GetMapping("/me")
	public AuthResponse currentUser(@AuthenticationPrincipal String email) {
		if (email == null || email.isBlank() || "anonymousUser".equals(email)) {
			return new AuthResponse("Aucune session active.", null, null, false);
		}
		User user = authService.getAuthenticatedUser(email);
		var permissions = accessControlService.authorities(user.getEmail(), user.getRole().name()).stream()
				.map(org.springframework.security.core.authority.SimpleGrantedAuthority::getAuthority).toList();
		return new AuthResponse("Session valide.", user.getName(), user.getRole().name(), true, permissions);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		ResponseCookie cookie = ResponseCookie
				.from(JwtAuthenticationFilter.COOKIE_NAME, "")
				.httpOnly(true)
				.secure(secureCookie)
				.sameSite("Strict")
				.path("/api")
				.maxAge(Duration.ZERO)
				.build();
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, cookie.toString())
				.build();
	}
}
