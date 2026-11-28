package com.example.backend.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.backend.dto.coach.CoachAiGenerationRequest;
import com.example.backend.entity.AiModel;
import com.example.backend.entity.AiModuleSettings;
import com.example.backend.entity.AiUsageLog;
import com.example.backend.repository.AiModelRepository;
import com.example.backend.repository.AiModuleSettingsRepository;
import com.example.backend.repository.AiUsageLogRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class CoachAiGenerationService {
	private final AiModuleSettingsRepository settingsRepository;
	private final AiModelRepository modelRepository;
	private final AiUsageLogRepository usageRepository;
	private final CoachWorkspaceService workspace;
	private final AiSecretCipher cipher;
	private final ObjectMapper mapper;
	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

	public CoachAiGenerationService(AiModuleSettingsRepository settingsRepository, AiModelRepository modelRepository,
			AiUsageLogRepository usageRepository, CoachWorkspaceService workspace, AiSecretCipher cipher, ObjectMapper mapper) {
		this.settingsRepository = settingsRepository;
		this.modelRepository = modelRepository;
		this.usageRepository = usageRepository;
		this.workspace = workspace;
		this.cipher = cipher;
		this.mapper = mapper;
	}

	public Map<String, String> generate(String principal, CoachAiGenerationRequest request) {
		workspace.profile(principal);
		Map<String, Object> clientDetails = Map.of();
		if (request.clientEmail() != null) {
			Map<String, Object> client = workspace.list(principal, "clients", null, request.clientEmail()).stream().findFirst()
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce client n’est pas dans votre base."));
			Object details = client.get("details");
			if (details instanceof Map<?, ?> map) {
				clientDetails = map.entrySet().stream().filter(entry -> entry.getKey() instanceof String)
						.collect(java.util.stream.Collectors.toMap(entry -> (String) entry.getKey(), Map.Entry::getValue));
			}
		}
		AiModuleSettings settings = settingsRepository.findById(1L)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Le module IA n’est pas configuré."));
		if (!settings.isEnabled() || !settings.isCoachGenerationEnabled()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "La génération IA est désactivée par FitGoal.");
		}
		Instant dayStart = Instant.now().atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
		int used = usageRepository.findAllByCreatedAtAfterOrderByCreatedAtDesc(dayStart).stream()
				.mapToInt(AiUsageLog::getRequests).sum();
		if (used >= settings.getRequestsPerDay()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Le quota de génération IA est atteint pour aujourd’hui.");
		Long modelId = settings.getActiveModelId();
		AiModel model = modelId == null ? null : modelRepository.findById(modelId).orElse(null);
		if (model == null || !model.isEnabled() || model.getEndpointUrl() == null || model.getEndpointUrl().isBlank()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Aucun modèle de génération actif n’est configuré.");
		}

		String goal = request.goal() == null || request.goal().isBlank() ? String.valueOf(clientDetails.getOrDefault("goal", "non précisé")) : request.goal();
		String level = request.level() == null || request.level().isBlank() ? String.valueOf(clientDetails.getOrDefault("level", "non précisé")) : request.level();
		String prompt = "Crée un brouillon de " + clean(request.contentType()) + " pour un client de coaching sportif. "
				+ "Objectif: " + clean(goal) + ". Niveau: " + clean(level) + ". "
				+ "Contraintes et précautions: " + clean(request.constraints()) + ". "
				+ "Réponds en français avec un contenu concret, progressif, structuré et prudent. "
				+ "N’invente pas de diagnostic médical; indique de demander conseil à un professionnel en cas de douleur ou condition médicale. "
				+ "Formate le résultat en texte lisible avec des titres et des listes.";
		Map<String, Object> payload = Map.of(
				"model", model.getModelCode(),
				"messages", List.of(
						Map.of("role", "system", "content", "Tu es un assistant de rédaction pour un coach sportif. Tu proposes des brouillons à faire valider par un coach."),
						Map.of("role", "user", "content", prompt)),
				"max_tokens", settings.getMaxTokensPerResponse(),
				"temperature", 0.6);
		long tokens = Math.max(1, prompt.length() / 4L);
		try {
			URI endpoint = URI.create(model.getEndpointUrl());
			if (!List.of("http", "https").contains(endpoint.getScheme())) throw new IllegalArgumentException("Endpoint invalide");
			HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(35))
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)));
			if (model.encryptedKey() != null && !model.encryptedKey().isBlank()) {
				requestBuilder.header("Authorization", "Bearer " + cipher.decrypt(model.encryptedKey()));
			}
			HttpResponse<String> response = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				log(model, tokens, "FAILED");
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Le fournisseur IA n’a pas pu générer le brouillon.");
			}
			JsonNode root = mapper.readTree(response.body());
			String content = extractContent(root);
			if (content.isBlank()) {
				log(model, tokens, "FAILED");
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La réponse du fournisseur IA est vide ou incompatible.");
			}
			JsonNode usage = root.path("usage");
			if (usage.has("total_tokens")) tokens = Math.max(1, usage.path("total_tokens").asLong(tokens));
			log(model, tokens, "SUCCESS");
			return Map.of("content", content);
		} catch (ResponseStatusException exception) {
			throw exception;
		} catch (Exception exception) {
			log(model, tokens, "FAILED");
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Connexion au fournisseur IA impossible.");
		}
	}

	private String extractContent(JsonNode root) {
		JsonNode choices = root.path("choices");
		if (choices.isArray() && !choices.isEmpty()) return choices.get(0).path("message").path("content").asText("").trim();
		if (root.hasNonNull("output_text")) return root.path("output_text").asText("").trim();
		if (root.hasNonNull("content")) return root.path("content").asText("").trim();
		return "";
	}

	private void log(AiModel model, long tokens, String outcome) {
		BigDecimal cost = model.getCostPerThousandTokens().multiply(BigDecimal.valueOf(tokens))
				.divide(BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP);
		usageRepository.save(new AiUsageLog(model.getId(), "COACH_CONTENT_GENERATION", 1, tokens, cost, outcome));
	}

	private String clean(String value) { return value == null || value.isBlank() ? "non précisé" : value.trim().replaceAll("[\\r\\n]+", " ").toLowerCase(Locale.ROOT); }
}
