package com.example.backend.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.RegisterRequest;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.UserRepository;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final CoachWorkspaceService coachWorkspace;

	public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, CoachWorkspaceService coachWorkspace) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.coachWorkspace = coachWorkspace;
	}

	@Transactional
	public User register(RegisterRequest request) {
		String email = normalizeEmail(request.email());
		if (request.inviteToken() != null && !request.inviteToken().isBlank()) {
			if (request.role() != RegisterRequest.AccountType.CLIENT) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Une invitation coach permet de créer un compte client.");
			}
			coachWorkspace.validateInvitation(request.inviteToken(), email);
		}
		if (userRepository.existsByEmail(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
		}

		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mot de passe est trop long.");
		}

		Role role = switch (request.role()) {
			case CLIENT -> Role.CLIENT;
			case COACH -> Role.COACH;
		};
		UserStatus status = UserStatus.ACTIVE;

		try {
			User user = new User(
					request.name().trim(),
					email,
					passwordEncoder.encode(request.password()),
					role,
					status);
			if (role == Role.COACH) {
				user.setSpecialties(request.specialties() == null ? null : request.specialties().trim());
				user.setCredentials(request.credentials() == null ? null : request.credentials().trim());
			} else {
				user.setAge(request.age());
				user.setHeightCm(request.heightCm());
				user.setWeightKg(request.weightKg());
				user.setGoals(request.goals() == null ? null : request.goals().trim());
				user.setFitnessLevel(request.fitnessLevel() == null ? null : request.fitnessLevel().trim());
			}
			User saved = userRepository.saveAndFlush(user);
			if (request.inviteToken() != null && !request.inviteToken().isBlank()) {
				coachWorkspace.acceptInvitation(request.inviteToken(), saved);
			}
			return saved;
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Cette adresse e-mail est déjà utilisée.", exception);
		}
	}

	@Transactional
	public User authenticate(LoginRequest request) {
		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
					"Adresse e-mail ou mot de passe incorrect.");
		}

		String email = normalizeEmail(request.email());
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
						"Adresse e-mail ou mot de passe incorrect."));

		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
					"Adresse e-mail ou mot de passe incorrect.");
		}

		if (user.isArchived()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"Ce compte est archivé. Contactez l’assistance.");
		}
		if (user.getRole() == Role.COACH && user.getStatus() == UserStatus.PENDING) {
			user.setStatus(UserStatus.ACTIVE);
		}
		if (user.getStatus() != UserStatus.ACTIVE) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"Ce compte est suspendu ou ne peut pas se connecter. Contactez l’assistance.");
		}

		return user;
	}

	@Transactional(readOnly = true)
	public User getAuthenticatedUser(String email) {
		return userRepository.findByEmail(normalizeEmail(email))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
						"Session invalide. Veuillez vous reconnecter."));
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
