package com.example.backend.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.backend.dto.client.ClientPasswordRequest;
import com.example.backend.dto.client.ClientProfileRequest;
import com.example.backend.dto.client.ClientRecordRequest;
import com.example.backend.entity.ClientWorkspaceRecord;
import com.example.backend.entity.CoachWorkspaceRecord;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.ClientWorkspaceRepository;
import com.example.backend.repository.CoachWorkspaceRepository;
import com.example.backend.repository.UserRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class ClientWorkspaceService {
	private static final Logger log = LoggerFactory.getLogger(ClientWorkspaceService.class);
	private static final Set<String> RESOURCES = Set.of(
			"favorites", "searches", "metrics", "goals", "exercise-favorites", "workout-progress",
			"recommendations", "chat-conversations", "chat-messages", "notes");

	private final UserRepository users;
	private final ClientWorkspaceRepository clientRecords;
	private final CoachWorkspaceRepository coachRecords;
	private final ObjectMapper mapper;
	private final PasswordEncoder passwordEncoder;
	private final JavaMailSender mail;

	public ClientWorkspaceService(UserRepository users, ClientWorkspaceRepository clientRecords,
			CoachWorkspaceRepository coachRecords, ObjectMapper mapper, PasswordEncoder passwordEncoder, JavaMailSender mail) {
		this.users = users;
		this.clientRecords = clientRecords;
		this.coachRecords = coachRecords;
		this.mapper = mapper;
		this.passwordEncoder = passwordEncoder;
		this.mail = mail;
	}

	@Transactional(readOnly = true)
	public Map<String, Object> profile(String principal) {
		User client = client(principal);
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("id", client.getId()); result.put("name", client.getName()); result.put("email", client.getEmail());
		result.put("phone", client.getPhone()); result.put("age", client.getAge()); result.put("heightCm", client.getHeightCm());
		result.put("weightKg", client.getWeightKg()); result.put("goals", client.getGoals()); result.put("fitnessLevel", client.getFitnessLevel());
		result.put("photoUrl", client.getPhotoUrl()); result.put("notificationPreferences", client.getNotificationPreferences());
		result.put("createdAt", client.getCreatedAt());
		return result;
	}

	@Transactional
	public Map<String, Object> updateProfile(String principal, ClientProfileRequest request) {
		User client = client(principal);
		String email = normalize(request.email());
		if (users.existsByEmailIgnoreCaseAndIdNot(email, client.getId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
		}
		boolean emailChanged = !client.getEmail().equalsIgnoreCase(email);
		client.setName(request.name().trim()); client.setEmail(email); client.setPhone(blank(request.phone()));
		client.setAge(request.age()); client.setHeightCm(request.heightCm()); client.setWeightKg(request.weightKg());
		client.setGoals(blank(request.goals())); client.setFitnessLevel(blank(request.fitnessLevel()));
		client.setPhotoUrl(blank(request.photoUrl())); client.setNotificationPreferences(blank(request.notificationPreferences()));
		if (emailChanged) client.revokeSessions();
		Map<String, Object> result = new LinkedHashMap<>(profile(email));
		result.put("reauthenticate", emailChanged);
		return result;
	}

	@Transactional
	public void changePassword(String principal, ClientPasswordRequest request) {
		User client = client(principal);
		if (!passwordEncoder.matches(request.currentPassword(), client.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Le mot de passe actuel est incorrect.");
		}
		if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nouveau mot de passe est trop long.");
		}
		client.setPasswordHash(passwordEncoder.encode(request.newPassword()));
	}

	@Transactional
	public void deactivate(String principal) {
		User client = client(principal);
		client.setStatus(UserStatus.SUSPENDED);
		client.revokeSessions();
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> coaches(String principal, String query, String specialty, BigDecimal maxPrice) {
		String email = client(principal).getEmail();
		String q = normalizeSearch(query);
		String spec = normalizeSearch(specialty);
		Set<String> favorites = clientRecords.findAllByClientEmailAndResourceOrderByUpdatedAtDesc(email, "favorites").stream()
				.map(ClientWorkspaceRecord::getCoachEmail).filter(value -> value != null).collect(java.util.stream.Collectors.toSet());
		return users.findAllByRoleAndStatusAndArchivedFalse(Role.COACH, UserStatus.ACTIVE).stream()
			.filter(coach -> q.isEmpty() || contains(coach.getName(), q) || contains(coach.getSpecialties(), q))
			.filter(coach -> spec.isEmpty() || contains(coach.getSpecialties(), spec))
			.map(coach -> coachCard(coach, favorites.contains(coach.getEmail())))
			.filter(card -> maxPrice == null || offers(card).stream().anyMatch(offer -> price(offer).compareTo(maxPrice) <= 0))
			.toList();
	}

	@Transactional(readOnly = true)
	public Map<String, Object> coachDetails(String principal, String coachEmail) {
		User client = client(principal);
		User coach = activeCoach(coachEmail);
		boolean favorite = clientRecords.existsByClientEmailAndResourceAndCoachEmail(client.getEmail(), "favorites", coach.getEmail());
		return coachCard(coach, favorite);
	}

	@Transactional
	public Map<String, Object> toggleFavorite(String principal, String coachEmail) {
		User client = client(principal);
		User coach = activeCoach(coachEmail);
		List<ClientWorkspaceRecord> existing = clientRecords.findAllByClientEmailAndResourceOrderByUpdatedAtDesc(client.getEmail(), "favorites").stream()
				.filter(item -> coach.getEmail().equalsIgnoreCase(item.getCoachEmail())).toList();
		if (!existing.isEmpty()) {
			clientRecords.deleteAll(existing);
			return Map.of("favorite", false);
		}
		clientRecords.save(new ClientWorkspaceRecord(client.getEmail(), coach.getEmail(), null, "favorites", coach.getName(),
				"Coach ajouté aux favoris.", "ACTIVE", "{}"));
		return Map.of("favorite", true);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> listRecords(String principal, String resource, String search) {
		String email = client(principal).getEmail();
		String kind = resource(resource);
		String query = normalizeSearch(search);
		return clientRecords.findAllByClientEmailAndResourceOrderByUpdatedAtDesc(email, kind).stream()
				.filter(item -> query.isEmpty() || contains(item.getTitle(), query) || contains(item.getSummary(), query))
				.map(this::clientResponse).toList();
	}

	@Transactional
	public Map<String, Object> createRecord(String principal, String resource, ClientRecordRequest request) {
		User client = client(principal);
		String kind = resource(resource);
		String coachEmail = normalizeOptionalEmail(request.coachEmail());
		if (coachEmail != null) activeCoach(coachEmail);
		if ("favorites".equals(kind)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Utilisez l’action favoris d’un coach.");
		ClientWorkspaceRecord item = clientRecords.save(new ClientWorkspaceRecord(client.getEmail(), coachEmail,
				request.linkedRecordId(), kind, request.title().trim(), blank(request.summary()), status(request.status()), serialize(request.details())));
		return clientResponse(item);
	}

	@Transactional
	public Map<String, Object> updateRecord(String principal, String resource, long id, ClientRecordRequest request) {
		User client = client(principal);
		String kind = resource(resource);
		ClientWorkspaceRecord item = clientRecords.findByIdAndClientEmailAndResource(id, client.getEmail(), kind)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Élément introuvable."));
		String coachEmail = normalizeOptionalEmail(request.coachEmail());
		if (coachEmail != null) activeCoach(coachEmail);
		item.update(coachEmail, request.linkedRecordId(), request.title().trim(), blank(request.summary()),
				status(request.status()), serialize(request.details()));
		return clientResponse(item);
	}

	@Transactional
	public void deleteRecord(String principal, String resource, long id) {
		User client = client(principal);
		ClientWorkspaceRecord item = clientRecords.findByIdAndClientEmailAndResource(id, client.getEmail(), resource(resource))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Élément introuvable."));
		clientRecords.delete(item);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> subscriptions(String principal) {
		String email = client(principal).getEmail();
		return coachRecords.findAllByResourceAndClientEmailOrderByUpdatedAtDesc("subscriptions", email).stream().map(this::coachResponse).toList();
	}

	@Transactional
	public Map<String, Object> subscribe(String principal, String coachEmail, long offerId) {
		User client = client(principal);
		User coach = activeCoach(coachEmail);
		CoachWorkspaceRecord offer = coachRecords.findByIdAndCoachEmailAndResource(offerId, coach.getEmail(), "offers")
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable."));
		if (!"ACTIVE".equals(offer.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette offre n’est plus disponible.");
		Map<String, Object> details = new LinkedHashMap<>();
		details.putAll(readDetails(offer.getDetailsJson())); details.put("offerId", offer.getId()); details.put("paymentStatus", "PENDING");
		CoachWorkspaceRecord subscription = coachRecords.save(new CoachWorkspaceRecord(coach.getEmail(), "subscriptions", client.getEmail(),
				offer.getTitle(), "Paiement à confirmer pour activer l’abonnement.", "PENDING", serialize(details)));
		return coachResponse(subscription);
	}

	@Transactional
	public Map<String, Object> cancelSubscription(String principal, long id) {
		User client = client(principal);
		CoachWorkspaceRecord subscription = coachRecords.findByIdAndClientEmailAndResource(id, client.getEmail(), "subscriptions")
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Abonnement introuvable."));
		subscription.update(client.getEmail(), subscription.getTitle(), "Résilié par le client.", "CANCELLED", subscription.getDetailsJson());
		return coachResponse(subscription);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> programs(String principal) {
		String email = client(principal).getEmail();
		return coachRecords.findAllByResourceAndClientEmailOrderByUpdatedAtDesc("assignments", email).stream().map(assignment -> {
			Map<String, Object> result = new LinkedHashMap<>(coachResponse(assignment));
			String programName = String.valueOf(readDetails(assignment.getDetailsJson()).getOrDefault("programName", ""));
			coachRecords.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(assignment.getCoachEmail(), "programs").stream()
					.filter(program -> program.getTitle().equalsIgnoreCase(programName)).findFirst()
					.ifPresent(program -> result.put("program", coachResponse(program)));
			return result;
		}).toList();
	}

	@Transactional
	public Map<String, Object> createWorkoutProgress(String principal, long assignmentId, String sessionName, String note, String status) {
		User client = client(principal);
		CoachWorkspaceRecord assignment = coachRecords.findByIdAndClientEmailAndResource(assignmentId, client.getEmail(), "assignments")
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Programme attribué introuvable."));
		Map<String, Object> details = new LinkedHashMap<>();
		details.put("assignmentId", assignmentId); details.put("sessionName", sessionName); details.put("completedAt", Instant.now().toString());
		ClientWorkspaceRecord progress = clientRecords.save(new ClientWorkspaceRecord(client.getEmail(), assignment.getCoachEmail(), assignmentId,
				"workout-progress", sessionName, blank(note), status(status), serialize(details)));
		return clientResponse(progress);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> messages(String principal) {
		String email = client(principal).getEmail();
		return coachRecords.findAllByResourceAndClientEmailOrderByUpdatedAtDesc("messages", email).stream().map(this::coachResponse).toList();
	}

	@Transactional
	public Map<String, Object> sendMessage(String principal, String coachEmail, String subject, String content) {
		User client = client(principal);
		User coach = activeCoach(coachEmail);
		if (content == null || content.isBlank() || content.length() > 5000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le message est vide ou trop long.");
		Map<String, Object> details = Map.of("content", content.trim(), "direction", "CLIENT_TO_COACH", "sentAt", Instant.now().toString());
		CoachWorkspaceRecord message = coachRecords.save(new CoachWorkspaceRecord(coach.getEmail(), "messages", client.getEmail(),
				blank(subject) == null ? "Message de " + client.getName() : subject.trim(), content.trim(), "UNREAD", serialize(details)));
		boolean notificationSent = true;
		try {
			SimpleMailMessage email = new SimpleMailMessage(); email.setTo(coach.getEmail());
			email.setSubject("Nouveau message FitGoal de " + client.getName()); email.setText(content.trim()); mail.send(email);
		} catch (MailException exception) {
			notificationSent = false;
			log.warn("Client message {} from {} to {} was saved, but its email notification could not be sent.",
					message.getId(), client.getEmail(), coach.getEmail(), exception);
		}
		Map<String, Object> result = new LinkedHashMap<>(coachResponse(message));
		result.put("notificationSent", notificationSent);
		return result;
	}

	@Transactional
	public Map<String, Object> markMessageRead(String principal, long id, boolean read) {
		String email = client(principal).getEmail();
		CoachWorkspaceRecord message = coachRecords.findByIdAndClientEmailAndResource(id, email, "messages")
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message introuvable."));
		message.update(email, message.getTitle(), message.getSummary(), read ? "READ" : "UNREAD", message.getDetailsJson());
		return coachResponse(message);
	}

	@Transactional
	public void deleteMessage(String principal, long id) {
		String email = client(principal).getEmail();
		CoachWorkspaceRecord message = coachRecords.findByIdAndClientEmailAndResource(id, email, "messages")
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message introuvable."));
		coachRecords.delete(message);
	}

	private User client(String principal) {
		if (principal == null || principal.isBlank() || "anonymousUser".equals(principal)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
		User user = users.findByEmail(normalize(principal)).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
		if (user.getRole() != Role.CLIENT || user.getStatus() != UserStatus.ACTIVE || user.isArchived()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Un compte client actif est requis.");
		}
		return user;
	}

	private User activeCoach(String email) {
		if (email == null || email.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coach manquant.");
		User coach = users.findByEmail(normalize(email)).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coach introuvable."));
		if (coach.getRole() != Role.COACH || coach.getStatus() != UserStatus.ACTIVE || coach.isArchived()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Coach introuvable.");
		}
		return coach;
	}

	private Map<String, Object> coachCard(User coach, boolean favorite) {
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("name", coach.getName()); result.put("email", coach.getEmail()); result.put("specialties", coach.getSpecialties());
		result.put("credentials", coach.getCredentials()); result.put("phone", coach.getPhone()); result.put("favorite", favorite);
		result.put("offers", coachRecords.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(coach.getEmail(), "offers").stream()
				.filter(offer -> "ACTIVE".equals(offer.getStatus())).map(this::coachResponse).toList());
		return result;
	}

	private List<Map<String, Object>> offers(Map<String, Object> coachCard) {
		Object value = coachCard.get("offers");
		return value instanceof List<?> list ? list.stream().filter(Map.class::isInstance).map(item -> (Map<String, Object>) item).toList() : List.of();
	}

	private BigDecimal price(Map<String, Object> offer) {
		Object details = offer.get("details");
		if (details instanceof Map<?, ?> map) try { Object value = map.get("price"); return new BigDecimal(value == null ? "0" : String.valueOf(value)); } catch (Exception ignored) { }
		return BigDecimal.ZERO;
	}

	private Map<String, Object> coachResponse(CoachWorkspaceRecord item) {
		Map<String, Object> result = new LinkedHashMap<>(); result.put("id", item.getId()); result.put("resource", item.getResource());
		result.put("coachEmail", item.getCoachEmail()); result.put("clientEmail", item.getClientEmail()); result.put("title", item.getTitle());
		result.put("summary", item.getSummary()); result.put("status", item.getStatus()); result.put("details", readDetails(item.getDetailsJson()));
		result.put("createdAt", item.getCreatedAt()); result.put("updatedAt", item.getUpdatedAt()); return result;
	}

	private Map<String, Object> clientResponse(ClientWorkspaceRecord item) {
		Map<String, Object> result = new LinkedHashMap<>(); result.put("id", item.getId()); result.put("resource", item.getResource());
		result.put("coachEmail", item.getCoachEmail()); result.put("linkedRecordId", item.getLinkedRecordId()); result.put("title", item.getTitle());
		result.put("summary", item.getSummary()); result.put("status", item.getStatus()); result.put("details", readDetails(item.getDetailsJson()));
		result.put("createdAt", item.getCreatedAt()); result.put("updatedAt", item.getUpdatedAt()); return result;
	}

	private Map<String, Object> readDetails(String json) {
		try { return mapper.readValue(json, new TypeReference<Map<String, Object>>() {}); }
		catch (JacksonException exception) { return Map.of(); }
	}

	private String serialize(Map<String, Object> details) {
		try { String json = mapper.writeValueAsString(details == null ? Map.of() : details); if (json.length() > 20000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les détails dépassent la taille autorisée."); return json; }
		catch (JacksonException exception) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Détails JSON invalides."); }
	}

	private String resource(String value) {
		if (value == null || !RESOURCES.contains(value)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ressource client inconnue.");
		return value;
	}
	private String status(String value) {
		if (value == null || value.isBlank()) return "ACTIVE";
		String normalized = value.trim().toUpperCase(Locale.ROOT);
		if (!normalized.matches("[A-Z_]{2,32}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut invalide.");
		return normalized;
	}
	private String normalize(String value) { return value.trim().toLowerCase(Locale.ROOT); }
	private String normalizeOptionalEmail(String value) { return blank(value) == null ? null : normalize(value); }
	private String normalizeSearch(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
	private String blank(String value) { return value == null || value.isBlank() ? null : value.trim(); }
	private boolean contains(String value, String query) { return value != null && value.toLowerCase(Locale.ROOT).contains(query); }
}
