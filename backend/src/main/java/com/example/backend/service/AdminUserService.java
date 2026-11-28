package com.example.backend.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.backend.dto.admin.AdminAuditLogResponse;
import com.example.backend.dto.admin.AdminUserDetailResponse;
import com.example.backend.dto.admin.AdminUserResponse;
import com.example.backend.dto.admin.AdminOverviewResponse;
import com.example.backend.dto.admin.CreateAdminUserRequest;
import com.example.backend.dto.admin.UpdateAdminUserRequest;
import com.example.backend.dto.admin.AdminOverviewResponse.MonthlyRegistration;
import com.example.backend.dto.admin.AdminOverviewResponse.RoleDistribution;
import com.example.backend.entity.AdminAuditLog;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.UserRepository;
import com.example.backend.repository.AdminAuditLogRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class AdminUserService {

	private final UserRepository userRepository;
	private final AdminAuditLogRepository auditLogRepository;
	private final PasswordEncoder passwordEncoder;

	public AdminUserService(
			UserRepository userRepository,
			AdminAuditLogRepository auditLogRepository,
			PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.auditLogRepository = auditLogRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public AdminOverviewResponse getOverview() {
		YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
		List<MonthlyRegistration> monthlyRegistrations = java.util.stream.IntStream.range(0, 12)
				.mapToObj(offset -> currentMonth.minusMonths(11L - offset))
				.map(month -> new MonthlyRegistration(
						month.getYear(),
						month.getMonthValue(),
						userRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
								month.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC),
								month.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC))))
				.toList();

		List<RoleDistribution> roleDistribution = java.util.Arrays.stream(Role.values())
				.map(role -> new RoleDistribution(role.name(), userRepository.countByRoleAndArchivedFalse(role)))
				.toList();
		List<AdminUserResponse> recentUsers = userRepository
				.findAllByArchivedFalseOrderByCreatedAtDesc(PageRequest.of(0, 8))
				.stream()
				.map(AdminUserResponse::from)
				.toList();

		return new AdminOverviewResponse(
				userRepository.countByArchivedFalse(),
				userRepository.countByStatusAndArchivedFalse(UserStatus.ACTIVE),
				userRepository.countByStatusAndArchivedFalse(UserStatus.PENDING),
				userRepository.countByStatusAndArchivedFalse(UserStatus.SUSPENDED),
				userRepository.countByRoleAndStatusAndArchivedFalse(Role.COACH, UserStatus.ACTIVE),
				userRepository.countByRoleAndStatusAndArchivedFalse(Role.COACH, UserStatus.PENDING),
				monthlyRegistrations,
				roleDistribution,
				recentUsers);
	}

	@Transactional(readOnly = true)
	public Page<AdminUserResponse> findUsers(
			String search,
			Role role,
			UserStatus status,
			LocalDate createdFrom,
			LocalDate createdTo,
			boolean includeArchived,
			int page,
			int size) {
		if (page < 0 || size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pagination invalide.");
		}
		validateDateRange(createdFrom, createdTo);

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
		return userRepository.findAll(userFilters(search, role, status, createdFrom, createdTo, includeArchived), pageable)
				.map(AdminUserResponse::from);
	}

	@Transactional
	public AdminUserResponse createUser(CreateAdminUserRequest request, String actorEmail) {
		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
		}
		validatePassword(request.password());
		UserStatus status = request.role() == Role.COACH ? UserStatus.PENDING : UserStatus.ACTIVE;
		User user = new User(
				request.name().trim(),
				email,
				passwordEncoder.encode(request.password()),
				request.role(),
				status);
		user.setPhone(normalizePhone(request.phone()));
		try {
			User saved = userRepository.saveAndFlush(user);
			recordAudit(actorEmail, saved.getId(), "USER_CREATED", "Compte créé avec le rôle " + saved.getRole());
			return AdminUserResponse.from(saved);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Cette adresse e-mail est déjà utilisée.", exception);
		}
	}

	@Transactional(readOnly = true)
	public AdminUserDetailResponse getUserDetails(long id) {
		User user = findUser(id);
		List<AdminAuditLogResponse> history = auditLogRepository
				.findTop50BySubjectUserIdOrderByOccurredAtDesc(id)
				.stream()
				.map(AdminAuditLogResponse::from)
				.toList();
		return new AdminUserDetailResponse(AdminUserResponse.from(user), history);
	}

	@Transactional
	public AdminUserResponse updateUser(long id, UpdateAdminUserRequest request, String actorEmail) {
		User user = findActiveUser(id);
		ensureNotSelf(user, actorEmail);
		String email = normalizeEmail(request.email());
		if (!email.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
		}
		user.setName(request.name().trim());
		user.setEmail(email);
		user.setPhone(normalizePhone(request.phone()));
		try {
			userRepository.saveAndFlush(user);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Cette adresse e-mail est déjà utilisée.", exception);
		}
		recordAudit(actorEmail, id, "USER_UPDATED", "Profil et coordonnées modifiés.");
		return AdminUserResponse.from(user);
	}

	@Transactional
	public void resetPassword(long id, String password, String actorEmail) {
		User user = findActiveUser(id);
		ensureNotSelf(user, actorEmail);
		validatePassword(password);
		user.setPasswordHash(passwordEncoder.encode(password));
		recordAudit(actorEmail, id, "PASSWORD_RESET", "Mot de passe réinitialisé par un administrateur.");
	}

	@Transactional
	public AdminUserResponse archiveUser(long id, String actorEmail) {
		User user = findActiveUser(id);
		ensureNotSelf(user, actorEmail);
		preventLastActiveAdminRemoval(user, user.getRole(), UserStatus.SUSPENDED);
		user.setArchived(true);
		recordAudit(actorEmail, id, "USER_ARCHIVED", "Compte archivé.");
		return AdminUserResponse.from(user);
	}

	@Transactional
	public AdminUserResponse restoreUser(long id, String actorEmail) {
		User user = findUser(id);
		if (!user.isArchived()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte n’est pas archivé.");
		}
		ensureNotSelf(user, actorEmail);
		user.setArchived(false);
		recordAudit(actorEmail, id, "USER_RESTORED", "Compte restauré.");
		return AdminUserResponse.from(user);
	}

	@Transactional
	public void deleteUserPermanently(long id, String actorEmail) {
		User user = findActiveUser(id);
		ensureNotSelf(user, actorEmail);
		preventLastActiveAdminRemoval(user, null, null);
		recordAudit(actorEmail, id, "USER_DELETED", "Compte supprimé définitivement.");
		auditLogRepository.flush();
		userRepository.delete(user);
	}

	@Transactional(readOnly = true)
	public List<AdminUserResponse> exportUsers(
			String search,
			Role role,
			UserStatus status,
			LocalDate createdFrom,
			LocalDate createdTo,
			boolean includeArchived) {
		validateDateRange(createdFrom, createdTo);
		return userRepository.findAll(
						userFilters(search, role, status, createdFrom, createdTo, includeArchived),
						Sort.by(Sort.Direction.DESC, "createdAt"))
				.stream()
				.map(AdminUserResponse::from)
				.toList();
	}

	@Transactional
	public AdminUserResponse updateRole(long id, Role role, String actingAdminEmail) {
		User user = findUser(id);
		ensureNotArchived(user);
		ensureNotSelf(user, actingAdminEmail);
		preventLastActiveAdminRemoval(user, role, user.getStatus());

		user.revokeCustomAccessRole();
		user.setRole(role);
		if (role == Role.COACH && user.getStatus() != UserStatus.SUSPENDED) {
			user.setStatus(UserStatus.PENDING);
		} else if (role != Role.COACH
				&& (user.getStatus() == UserStatus.PENDING || user.getStatus() == UserStatus.REJECTED)) {
			user.setStatus(UserStatus.ACTIVE);
		}
		recordAudit(actingAdminEmail, id, "ROLE_CHANGED", "Rôle modifié vers " + role + ".");
		return AdminUserResponse.from(user);
	}

	@Transactional
	public AdminUserResponse updateStatus(long id, UserStatus status, String reason, String actingAdminEmail) {
		User user = findUser(id);
		ensureNotArchived(user);
		ensureNotSelf(user, actingAdminEmail);

		if (status == UserStatus.PENDING) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Un compte ne peut être mis en attente qu’à la suite d’une inscription coach.");
		}
		if (status == UserStatus.REJECTED
				&& (user.getRole() != Role.COACH || user.getStatus() != UserStatus.PENDING)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Seule une demande coach en attente peut être refusée.");
		}
		if (status == UserStatus.REJECTED && (reason == null || reason.isBlank())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Un motif est obligatoire pour refuser une demande coach.");
		}
		if (status == UserStatus.SUSPENDED && user.getStatus() != UserStatus.ACTIVE) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Seul un compte actif peut être suspendu.");
		}
		boolean approvingCoach = user.getRole() == Role.COACH && user.getStatus() == UserStatus.PENDING;
		if (status == UserStatus.ACTIVE && user.getStatus() != UserStatus.SUSPENDED && !approvingCoach) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Seul un compte suspendu peut être réactivé.");
		}
		preventLastActiveAdminRemoval(user, user.getRole(), status);

		user.setStatus(status);
		String details = status == UserStatus.REJECTED
				? "Demande coach refusée : " + reason.trim()
				: "Statut modifié vers " + status + ".";
		recordAudit(actingAdminEmail, id, "STATUS_CHANGED", details);
		return AdminUserResponse.from(user);
	}

	private Specification<User> userFilters(
			String search,
			Role role,
			UserStatus status,
			LocalDate createdFrom,
			LocalDate createdTo,
			boolean includeArchived) {
		return (root, query, builder) -> {
			var predicates = new java.util.ArrayList<Predicate>();
			if (!includeArchived) {
				predicates.add(builder.isFalse(root.get("archived")));
			}
			if (role != null) {
				predicates.add(builder.equal(root.get("role"), role));
			}
			if (status != null) {
				predicates.add(builder.equal(root.get("status"), status));
			}
			if (createdFrom != null) {
				predicates.add(builder.greaterThanOrEqualTo(
						root.get("createdAt"), createdFrom.atStartOfDay().toInstant(ZoneOffset.UTC)));
			}
			if (createdTo != null) {
				predicates.add(builder.lessThan(
						root.get("createdAt"), createdTo.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)));
			}
			if (search != null && !search.isBlank()) {
				String term = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
				Predicate nameMatch = builder.like(builder.lower(root.get("name")), term);
				Predicate emailMatch = builder.like(builder.lower(root.get("email")), term);
				try {
					long userId = Long.parseLong(search.trim());
					predicates.add(builder.or(nameMatch, emailMatch, builder.equal(root.get("id"), userId)));
				} catch (NumberFormatException exception) {
					predicates.add(builder.or(nameMatch, emailMatch));
				}
			}
			return builder.and(predicates.toArray(Predicate[]::new));
		};
	}

	private User findUser(long id) {
		return userRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
	}

	private User findActiveUser(long id) {
		User user = findUser(id);
		ensureNotArchived(user);
		return user;
	}

	private void ensureNotArchived(User user) {
		if (user.isArchived()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte est archivé.");
		}
	}

	private void ensureNotSelf(User user, String actingAdminEmail) {
		if (actingAdminEmail == null || user.getEmail().equalsIgnoreCase(actingAdminEmail)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Vous ne pouvez pas modifier votre propre compte administrateur.");
		}
	}

	private void preventLastActiveAdminRemoval(User user, Role nextRole, UserStatus nextStatus) {
		boolean isActiveAdmin = !user.isArchived()
				&& user.getRole() == Role.ADMIN && user.getStatus() == UserStatus.ACTIVE;
		boolean remainsActiveAdmin = nextRole == Role.ADMIN && nextStatus == UserStatus.ACTIVE;
		if (isActiveAdmin && !remainsActiveAdmin
				&& userRepository.countByRoleAndStatusAndArchivedFalse(Role.ADMIN, UserStatus.ACTIVE) <= 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Impossible de désactiver ou rétrograder le dernier administrateur actif.");
		}
	}

	private void validatePassword(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mot de passe est trop long.");
		}
	}

	private void validateDateRange(LocalDate createdFrom, LocalDate createdTo) {
		if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La date de début doit précéder la date de fin.");
		}
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private String normalizePhone(String phone) {
		return phone == null || phone.isBlank() ? null : phone.trim();
	}

	private void recordAudit(String actorEmail, Long subjectUserId, String action, String details) {
		auditLogRepository.save(new AdminAuditLog(
				Objects.requireNonNull(actorEmail, "An authenticated administrator is required."),
				subjectUserId,
				action,
				details));
	}
}
