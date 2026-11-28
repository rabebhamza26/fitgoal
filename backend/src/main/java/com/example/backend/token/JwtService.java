package com.example.backend.token;

import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.UserRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

	private final SecretKey signingKey;
	private final long expirationMillis;
	private final long rememberMeExpirationMillis;
	private final UserRepository userRepository;

	public JwtService(
			UserRepository userRepository,
			@Value("${application.security.jwt.secret-key}") String secret,
			@Value("${application.security.jwt.expiration:900000}") long expirationMillis,
			@Value("${application.security.jwt.remember-me-expiration:604800000}") long rememberMeExpirationMillis) {
		byte[] keyBytes = Decoders.BASE64.decode(secret);
		if (keyBytes.length < 32) {
			throw new IllegalArgumentException("JWT_SECRET must decode to at least 32 bytes.");
		}
		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
		this.expirationMillis = expirationMillis;
		this.rememberMeExpirationMillis = rememberMeExpirationMillis;
		this.userRepository = userRepository;
	}

	public String issueToken(User user, boolean rememberMe) {
		Instant now = Instant.now();
		long lifetime = rememberMe ? rememberMeExpirationMillis : expirationMillis;
		return Jwts.builder()
				.subject(user.getEmail())
				.claim("role", user.getRole().name())
				.claim("authVersion", user.getAuthVersion())
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plusMillis(lifetime)))
				.signWith(signingKey)
				.compact();
	}

	public Claims parseClaims(String token) {
		return Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}

	public boolean isCurrentActiveUser(String email, String tokenRole, Integer tokenAuthVersion) {
		return userRepository.findByEmail(email)
				.map(user -> !user.isArchived()
						&& user.getStatus() == UserStatus.ACTIVE
						&& user.getRole().name().equals(tokenRole)
						&& user.getAuthVersion() == (tokenAuthVersion == null ? 0 : tokenAuthVersion))
				.orElse(false);
	}
}
