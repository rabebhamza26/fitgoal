package com.example.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus; // <-- IMPORT AJOUTÉ
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint; // <-- IMPORT AJOUTÉ
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.example.backend.token.JwtAuthenticationFilter;
import com.example.backend.service.AccessControlService;

@Configuration
@EnableScheduling
public class SecurityConfig {

	@Bean
	SecurityFilterChain applicationSecurity(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter, AccessControlService accessControlService) throws Exception {
		return http
				.csrf(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(exceptions -> exceptions
						// CORRECTION ICI : Utilisation de la syntaxe standard
						.authenticationEntryPoint((request, response, exception) -> 
								response.sendError(HttpStatus.UNAUTHORIZED.value(), "Non autorisé")
						)
				)
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.GET, "/api/home").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/auth/me").permitAll()
						.requestMatchers(HttpMethod.POST,
								"/api/auth/register", "/api/auth/login", "/api/auth/logout").permitAll()
						.requestMatchers("/api/client/**").hasAuthority("ROLE_CLIENT")
						.requestMatchers("/api/coach/**").hasAuthority("ROLE_COACH")
						.requestMatchers("/api/admin/**").access((authentication, context) ->
								new AuthorizationDecision(accessControlService.hasAccess(authentication.get(), context.getRequest().getRequestURI())))
						.anyRequest().authenticated())
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
				.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}
}