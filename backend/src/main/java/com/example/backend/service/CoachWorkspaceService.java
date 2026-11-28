package com.example.backend.service;

import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.time.Instant;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.backend.dto.coach.CoachProfileRequest;
import com.example.backend.dto.coach.CoachClientOption;
import com.example.backend.dto.coach.CoachRecordRequest;
import com.example.backend.entity.CoachWorkspaceRecord;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.CoachWorkspaceRepository;
import com.example.backend.repository.UserRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class CoachWorkspaceService {
	private static final Set<String> RESOURCES = Set.of(
			"clients", "invitations", "exercises", "sessions", "programs", "assignments",
			"metrics", "offers", "subscriptions", "conversations", "messages", "ai-suggestions", "reports");

	private final CoachWorkspaceRepository records;
	private final UserRepository users;
	private final ObjectMapper mapper;
	private final JavaMailSender mailSender;
	private final String frontendUrl;

	public CoachWorkspaceService(CoachWorkspaceRepository records, UserRepository users, ObjectMapper mapper,
			JavaMailSender mailSender, @Value("${app.frontend.url:http://localhost:5175}") String frontendUrl) {
		this.records = records;
		this.users = users;
		this.mapper = mapper;
		this.mailSender = mailSender;
		this.frontendUrl = frontendUrl;
	}

	@Transactional(readOnly = true)
	public Map<String, Object> profile(String principal) {
		User coach = coach(principal);
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("id", coach.getId());
		result.put("name", coach.getName());
		result.put("email", coach.getEmail());
		result.put("phone", coach.getPhone());
		result.put("specialties", coach.getSpecialties());
		result.put("credentials", coach.getCredentials());
		result.put("status", coach.getStatus().name());
		result.put("createdAt", coach.getCreatedAt());
		return result;
	}

	@Transactional
	public Map<String, Object> updateProfile(String principal, CoachProfileRequest request) {
		User coach = coach(principal);
		coach.setName(request.name().trim());
		coach.setPhone(blankToNull(request.phone()));
		coach.setSpecialties(blankToNull(request.specialties()));
		coach.setCredentials(blankToNull(request.credentials()));
		return profile(principal);
	}

	@Transactional
	public void deactivate(String principal) {
		User coach = coach(principal);
		coach.setStatus(UserStatus.SUSPENDED);
		coach.revokeSessions();
	}

	@Transactional(readOnly = true)
	public Map<String, Object> summary(String principal) {
		String owner = coach(principal).getEmail();
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("clients", records.countByCoachEmailAndResourceAndStatus(owner, "clients", "ACTIVE"));
		result.put("programs", records.countByCoachEmailAndResource(owner, "programs"));
		result.put("assignments", records.countByCoachEmailAndResourceAndStatus(owner, "assignments", "ACTIVE"));
		result.put("unreadMessages", records.countByCoachEmailAndResourceAndStatus(owner, "messages", "UNREAD"));
		result.put("activeSubscriptions", records.countByCoachEmailAndResourceAndStatus(owner, "subscriptions", "ACTIVE"));
		result.put("reports", records.countByCoachEmailAndResource(owner, "reports"));
		List<CoachWorkspaceRecord> subscriptions = records.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(owner, "subscriptions");
		long activeSubscriptions = subscriptions.stream().filter(item -> "ACTIVE".equals(item.getStatus())).count();
		result.put("retentionRate", subscriptions.isEmpty() ? 0 : Math.round(activeSubscriptions * 1000.0 / subscriptions.size()) / 10.0);
		java.math.BigDecimal monthlyRevenue = subscriptions.stream().filter(item -> "ACTIVE".equals(item.getStatus()))
				.map(this::estimatedMonthlyValue).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
		result.put("estimatedMonthlyRevenue", monthlyRevenue);
		List<java.math.BigDecimal> attendance = records.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(owner, "metrics").stream()
				.filter(item -> "ACTIVE".equals(item.getStatus()))
				.map(this::attendanceValue).filter(value -> value != null).toList();
		result.put("attendanceRate", attendance.isEmpty() ? 0 : attendance.stream().reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add)
				.divide(java.math.BigDecimal.valueOf(attendance.size()), 1, java.math.RoundingMode.HALF_UP));
		return result;
	}

	@Transactional(readOnly = true)
	public List<CoachClientOption> availableClients(String principal) {
		String owner = coach(principal).getEmail();
		Set<String> linkedEmails = records.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(owner, "clients")
				.stream()
				.filter(record -> "ACTIVE".equals(record.getStatus()))
				.map(CoachWorkspaceRecord::getClientEmail)
				.filter(email -> email != null && !email.isBlank())
				.map(email -> email.trim().toLowerCase(Locale.ROOT))
				.collect(Collectors.toCollection(HashSet::new));
		if (linkedEmails.isEmpty()) return List.of();

		return users.findAllByRoleAndStatusAndArchivedFalse(Role.CLIENT, UserStatus.ACTIVE).stream()
				.filter(user -> linkedEmails.contains(user.getEmail().toLowerCase(Locale.ROOT)))
				.sorted(java.util.Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
				.map(user -> new CoachClientOption(user.getId(), user.getName(), user.getEmail()))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> list(String principal, String resource, String search, String clientEmail) {
		String owner = coach(principal).getEmail();
		String normalizedResource = resource(resource);
		String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
		String client = blankToNull(clientEmail);
		return records.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(owner, normalizedResource).stream()
				.filter(item -> query.isEmpty() || contains(item.getTitle(), query) || contains(item.getSummary(), query)
						|| contains(item.getClientEmail(), query))
				.filter(item -> client == null || client.equalsIgnoreCase(item.getClientEmail()))
				.map(this::response)
				.toList();
	}

	@Transactional
	public Map<String, Object> create(String principal, String resource, CoachRecordRequest request) {
		String owner = coach(principal).getEmail();
		String kind = resource(resource);
		String clientEmail = normalizeOptionalEmail(request.clientEmail());
		validateClient(owner, kind, clientEmail, null);
		Map<String, Object> details = request.details() == null ? new LinkedHashMap<>() : new LinkedHashMap<>(request.details());
		String inviteToken = null;
		Instant inviteExpires = null;
		String currentStatus = status(request.status());
		if ("invitations".equals(kind)) {
			inviteToken = UUID.randomUUID().toString();
			inviteExpires = Instant.now().plus(Duration.ofDays(7));
			String invitationUrl = frontendUrl.replaceAll("/$", "") + "/inscription?invitation=" + inviteToken;
			details.put("invitationUrl", invitationUrl);
			details.put("expiresAt", inviteExpires.toString());
			currentStatus = "PENDING";
		}
		CoachWorkspaceRecord item = records.save(new CoachWorkspaceRecord(owner, kind, clientEmail,
				request.title().trim(), blankToNull(request.summary()), currentStatus, serialize(details), inviteToken, inviteExpires));
		if ("invitations".equals(kind)) sendInvitation(item);
		if ("messages".equals(kind)) sendCoachMessage(item);
		return response(item);
	}

	@Transactional
	public Map<String, Object> update(String principal, String resource, long id, CoachRecordRequest request) {
		String owner = coach(principal).getEmail();
		String kind = resource(resource);
		CoachWorkspaceRecord item = findOwned(owner, kind, id);
		String clientEmail = normalizeOptionalEmail(request.clientEmail());
		validateClient(owner, kind, clientEmail, id);
		String previousDetails = item.getDetailsJson();
		Map<String, Object> details = request.details() == null ? new LinkedHashMap<>() : new LinkedHashMap<>(request.details());
		if ("invitations".equals(kind) && item.getInviteToken() != null) {
			details.put("invitationUrl", frontendUrl.replaceAll("/$", "") + "/inscription?invitation=" + item.getInviteToken());
			details.put("expiresAt", item.getInvitationExpiresAt() == null ? "" : item.getInvitationExpiresAt().toString());
		}
		item.update(clientEmail, request.title().trim(), blankToNull(request.summary()), status(request.status()),
				serialize(details));
		if ("messages".equals(kind) && !previousDetails.equals(item.getDetailsJson())) sendCoachMessage(item);
		return response(item);
	}

	@Transactional
	public void delete(String principal, String resource, long id) {
		String owner = coach(principal).getEmail();
		records.delete(findOwned(owner, resource(resource), id));
	}

	@Transactional
	public Map<String, Object> duplicate(String principal, String resource, long id) {
		String owner = coach(principal).getEmail();
		String kind = resource(resource);
		if (!Set.of("exercises", "sessions", "programs").contains(kind)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cette ressource ne peut pas être dupliquée.");
		}
		CoachWorkspaceRecord original = findOwned(owner, kind, id);
		CoachWorkspaceRecord copy = records.save(new CoachWorkspaceRecord(owner, kind, original.getClientEmail(),
				original.getTitle() + " (copie)", original.getSummary(), "DRAFT", original.getDetailsJson()));
		return response(copy);
	}

	@Transactional(readOnly = true)
	public String validateInvitation(String token, String invitedEmail) {
		CoachWorkspaceRecord invitation = invitation(token);
		if (invitation.getInvitationExpiresAt() == null || invitation.getInvitationExpiresAt().isBefore(Instant.now())) {
			throw new ResponseStatusException(HttpStatus.GONE, "Cette invitation a expiré.");
		}
		if (!Set.of("PENDING", "SENT").contains(invitation.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette invitation a déjà été utilisée.");
		}
		if (invitation.getClientEmail() == null || !invitation.getClientEmail().equalsIgnoreCase(invitedEmail)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "L’adresse e-mail ne correspond pas à l’invitation.");
		}
		coach(invitation.getCoachEmail());
		return invitation.getCoachEmail();
	}

	@Transactional
	public void acceptInvitation(String token, User client) {
		String coachEmail = validateInvitation(token, client.getEmail());
		CoachWorkspaceRecord invitation = invitation(token);
		invitation.update(invitation.getClientEmail(), invitation.getTitle(), invitation.getSummary(), "ACCEPTED", invitation.getDetailsJson());
		records.save(new CoachWorkspaceRecord(coachEmail, "clients", client.getEmail(), client.getName(),
				"Client invité depuis FitGoal.", "ACTIVE", serialize(Map.of("source", "INVITATION", "invitedAt", Instant.now().toString()))));
	}

	private void validateClient(String owner, String resource, String clientEmail, Long currentId) {
		if ("clients".equals(resource)) {
			if (clientEmail == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L’e-mail du client est obligatoire.");
			boolean exists = currentId == null
					? records.existsByCoachEmailAndResourceAndClientEmailIgnoreCase(owner, "clients", clientEmail)
					: records.existsByCoachEmailAndResourceAndClientEmailIgnoreCaseAndIdNot(owner, "clients", clientEmail, currentId);
			if (exists) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce client figure déjà dans votre base.");
			}
			return;
		}
		if ("invitations".equals(resource)) {
			if (clientEmail == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L’e-mail du client invité est obligatoire.");
			return;
		}
		if (clientEmail != null && !records.existsByCoachEmailAndResourceAndClientEmailIgnoreCase(owner, "clients", clientEmail)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez un client de votre base.");
		}
	}

	private User coach(String principal) {
		if (principal == null || principal.isBlank()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
		User user = users.findByEmail(principal.trim().toLowerCase(Locale.ROOT))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
		if (user.getRole() != Role.COACH || user.getStatus() != UserStatus.ACTIVE || user.isArchived()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Un compte coach actif est requis.");
		}
		return user;
	}

	private CoachWorkspaceRecord findOwned(String owner, String kind, long id) {
		return records.findByIdAndCoachEmailAndResource(id, owner, kind)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Élément introuvable."));
	}

	private CoachWorkspaceRecord invitation(String token) {
		if (token == null || token.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code d’invitation manquant.");
		return records.findByResourceAndInviteToken("invitations", token)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation introuvable."));
	}

	private void sendInvitation(CoachWorkspaceRecord item) {
		try {
			String invitationMessage = item.getSummary();
			try {
				String detailMessage = mapper.readTree(item.getDetailsJson()).path("message").asText("").trim();
				if (!detailMessage.isBlank()) invitationMessage = detailMessage;
			} catch (JacksonException ignored) { }
			SimpleMailMessage mail = new SimpleMailMessage();
			mail.setTo(item.getClientEmail());
			mail.setSubject("Votre coach vous invite à rejoindre FitGoal");
			mail.setText((invitationMessage == null ? "Votre coach vous invite à rejoindre FitGoal." : invitationMessage)
					+ "\n\nCréez votre compte client avec cette adresse e-mail : " + item.getClientEmail()
					+ "\n\nInvitation valable 7 jours. Lien : " + frontendUrl.replaceAll("/$", "") + "/inscription?invitation=" + item.getInviteToken());
			mailSender.send(mail);
			item.update(item.getClientEmail(), item.getTitle(), item.getSummary(), "SENT", item.getDetailsJson());
		} catch (MailException ignored) {
			// The coach can still copy the invitation URL from the saved invitation.
		}
	}

	private void sendCoachMessage(CoachWorkspaceRecord item) {
		if (item.getClientEmail() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez un client destinataire.");
		try {
			String content = mapper.readTree(item.getDetailsJson()).path("content").asText("").trim();
			if (content.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le message ne peut pas être vide.");
			User coach = coach(item.getCoachEmail());
			SimpleMailMessage mail = new SimpleMailMessage();
			mail.setTo(item.getClientEmail());
			mail.setSubject("Message de votre coach " + coach.getName() + " · " + item.getTitle());
			mail.setText("Bonjour,\n\n" + content + "\n\n— " + coach.getName() + "\nFitGoal");
			mailSender.send(mail);
		} catch (MailException exception) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Le message n’a pas pu être envoyé. Vérifiez le service e-mail puis réessayez.");
		} catch (JacksonException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le contenu du message est invalide.");
		}
	}

	private String resource(String value) {
		if (value == null || !RESOURCES.contains(value)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ressource Coach inconnue.");
		return value;
	}

	private String status(String value) {
		if (value == null || value.isBlank()) return "ACTIVE";
		String normalized = value.trim().toUpperCase(Locale.ROOT);
		if (!normalized.matches("[A-Z_]{2,32}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut invalide.");
		return normalized;
	}

	private String serialize(Map<String, Object> details) {
		try {
			String json = mapper.writeValueAsString(details == null ? Map.of() : details);
			if (json.length() > 20000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les détails dépassent la taille autorisée.");
			return json;
		} catch (JacksonException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Détails JSON invalides.");
		}
	}

	private java.math.BigDecimal estimatedMonthlyValue(CoachWorkspaceRecord item) {
		try {
			var details = mapper.readTree(item.getDetailsJson());
			java.math.BigDecimal price = new java.math.BigDecimal(details.path("price").asText("0"));
			int duration = Math.max(1, details.path("durationDays").asInt(30));
			return price.multiply(java.math.BigDecimal.valueOf(30)).divide(java.math.BigDecimal.valueOf(duration), 2, java.math.RoundingMode.HALF_UP);
		} catch (Exception ignored) { return java.math.BigDecimal.ZERO; }
	}

	private java.math.BigDecimal attendanceValue(CoachWorkspaceRecord item) {
		try {
			var details = mapper.readTree(item.getDetailsJson());
			String measurement = details.path("measurement").asText("").toLowerCase(Locale.ROOT);
			if (!measurement.contains("assid") && !measurement.contains("attendance")) return null;
			return new java.math.BigDecimal(details.path("value").asText(""));
		} catch (Exception ignored) { return null; }
	}

	private Map<String, Object> response(CoachWorkspaceRecord item) {
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("id", item.getId());
		result.put("resource", item.getResource());
		result.put("clientEmail", item.getClientEmail());
		result.put("title", item.getTitle());
		result.put("summary", item.getSummary());
		result.put("status", item.getStatus());
		try {
			result.put("details", mapper.readValue(item.getDetailsJson(), new TypeReference<Map<String, Object>>() {}));
		} catch (JacksonException exception) {
			result.put("details", Map.of());
		}
		result.put("createdAt", item.getCreatedAt());
		result.put("updatedAt", item.getUpdatedAt());
		return result;
	}

	private boolean contains(String value, String query) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(query);
	}

	private String normalizeOptionalEmail(String email) {
		String value = blankToNull(email);
		return value == null ? null : value.toLowerCase(Locale.ROOT);
	}

	private String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
