package com.example.backend.token;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.backend.entity.Role;
import com.example.backend.service.AccessControlService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	public static final String COOKIE_NAME = "fitgoal_access";

	private final JwtService jwtService;
	private final AccessControlService accessControlService;

	public JwtAuthenticationFilter(JwtService jwtService, AccessControlService accessControlService) {
		this.jwtService = jwtService;
		this.accessControlService = accessControlService;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String token = readBearerToken(request);
		if (token == null) {
			token = readCookieToken(request);
		}

		if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
			try {
				Claims claims = jwtService.parseClaims(token);
				String subject = claims.getSubject();
				String role = claims.get("role", String.class);
				Object authVersionClaim = claims.get("authVersion");
				Integer authVersion = null;
				if (authVersionClaim instanceof Number version) {
					long versionValue = version.longValue();
					if (versionValue < 0 || versionValue > Integer.MAX_VALUE) {
						throw new IllegalArgumentException("Invalid JWT auth version.");
					}
					authVersion = (int) versionValue;
				} else if (authVersionClaim != null) {
					throw new IllegalArgumentException("Invalid JWT auth version.");
				}
				if (subject != null && role != null
						&& jwtService.isCurrentActiveUser(subject, role, authVersion)) {
					var authentication = new UsernamePasswordAuthenticationToken(
							subject,
							null,
							accessControlService.authorities(subject, Role.valueOf(role).name()));
					SecurityContextHolder.getContext().setAuthentication(authentication);
				}
			} catch (JwtException | IllegalArgumentException exception) {
				SecurityContextHolder.clearContext();
			}
		}

		filterChain.doFilter(request, response);
	}

	private String readBearerToken(HttpServletRequest request) {
		String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (authorization != null && authorization.startsWith("Bearer ")) {
			return authorization.substring(7).trim();
		}
		return null;
	}

	private String readCookieToken(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}
		for (Cookie cookie : cookies) {
			if (COOKIE_NAME.equals(cookie.getName())) {
				return cookie.getValue();
			}
		}
		return null;
	}
}
