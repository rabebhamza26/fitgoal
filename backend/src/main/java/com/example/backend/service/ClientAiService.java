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
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.backend.dto.client.ClientAiRequest;
import com.example.backend.entity.AiModel;
import com.example.backend.entity.AiModuleSettings;
import com.example.backend.entity.AiUsageLog;
import com.example.backend.repository.AiModelRepository;
import com.example.backend.repository.AiModuleSettingsRepository;
import com.example.backend.repository.AiUsageLogRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class ClientAiService {
	private final AiModuleSettingsRepository settingsRepository;
	private final AiModelRepository modelRepository;
	private final AiUsageLogRepository usageRepository;
	private final ClientWorkspaceService workspace;
	private final AiSecretCipher cipher;
	private final ObjectMapper mapper;
	private final Environment environment;
	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

	public ClientAiService(AiModuleSettingsRepository settingsRepository, AiModelRepository modelRepository,
			AiUsageLogRepository usageRepository, ClientWorkspaceService workspace, AiSecretCipher cipher,
			ObjectMapper mapper, Environment environment) {
		this.settingsRepository=settingsRepository; this.modelRepository=modelRepository; this.usageRepository=usageRepository;
		this.workspace=workspace; this.cipher=cipher; this.mapper=mapper; this.environment=environment;
	}

	public Map<String,String> recommend(String principal, ClientAiRequest request) { return invoke(principal, request, false); }
	public Map<String,String> chat(String principal, ClientAiRequest request) { return invoke(principal, request, true); }

	private Map<String,String> invoke(String principal, ClientAiRequest request, boolean chatbot) {
		Map<String,Object> profile=workspace.profile(principal);
		boolean demoMode=environment.acceptsProfiles(Profiles.of("demo"));
		AiModuleSettings settings=settingsRepository.findById(1L).orElse(null);
		if(settings==null) {
			if(demoMode) return demoResponse(request,profile,chatbot);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Le module IA n’est pas configuré.");
		}
		boolean featureEnabled=chatbot?settings.isChatbotEnabled():settings.isRecommendationsEnabled();
		if(!settings.isEnabled()||!featureEnabled) {
			if(demoMode) return demoResponse(request,profile,chatbot);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Cette fonction IA est désactivée.");
		}
		Long id=settings.getActiveModelId(); AiModel model=id==null?null:modelRepository.findById(id).orElse(null);
		if(model==null||!model.isEnabled()||model.getEndpointUrl()==null||model.getEndpointUrl().isBlank()) {
			if(demoMode) return demoResponse(request,profile,chatbot);
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Aucun modèle IA actif n’est configuré.");
		}
		Instant dayStart=Instant.now().atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
		int used=usageRepository.findAllByCreatedAtAfterOrderByCreatedAtDesc(dayStart).stream().mapToInt(AiUsageLog::getRequests).sum();
		if(used>=settings.getRequestsPerDay()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Le quota IA quotidien est atteint.");
		String prompt=chatbot?request.prompt():"Propose une recommandation d’entraînement adaptée, concrète et progressive. N’établis aucun diagnostic médical. Objectif: "+clean(request.goal())+". Niveau: "+clean(String.valueOf(profile.getOrDefault("fitnessLevel","non précisé")))+". Données de profil: "+clean(request.context());
		Map<String,Object> payload=Map.of("model",model.getModelCode(),"messages",List.of(Map.of("role","system","content",chatbot?"Tu es un assistant de coaching sportif prudent. Réponds en français, sans diagnostic médical.":"Tu proposes des suggestions d’entraînement adaptées, à valider par le coach."),Map.of("role","user","content",prompt)),"max_tokens",settings.getMaxTokensPerResponse(),"temperature",0.5);
		long tokens=Math.max(1,prompt.length()/4L);
		try {
			URI uri=URI.create(model.getEndpointUrl()); if(!List.of("https","http").contains(uri.getScheme())) throw new IllegalArgumentException("URL invalide");
			HttpRequest.Builder builder=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(35)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)));
			if(model.encryptedKey()!=null&&!model.encryptedKey().isBlank()) builder.header("Authorization","Bearer "+cipher.decrypt(model.encryptedKey()));
			HttpResponse<String> response=http.send(builder.build(),HttpResponse.BodyHandlers.ofString());
			if(response.statusCode()<200||response.statusCode()>=300) {log(model,tokens,"FAILED",chatbot);throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Le fournisseur IA a refusé la demande.");}
			JsonNode root=mapper.readTree(response.body()); JsonNode choices=root.path("choices");
			String content=choices.isArray()&&!choices.isEmpty()?choices.get(0).path("message").path("content").asText("").trim():root.path("output_text").asText("").trim();
			if(content.isBlank()) throw new IllegalStateException("Réponse vide");
			if(root.path("usage").has("total_tokens")) tokens=Math.max(1,root.path("usage").path("total_tokens").asLong(tokens));
			log(model,tokens,"SUCCESS",chatbot);return Map.of("content",content);
		} catch(ResponseStatusException e){throw e;} catch(Exception e){log(model,tokens,"FAILED",chatbot);throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Connexion au fournisseur IA impossible.");}
	}
	private void log(AiModel model,long tokens,String outcome,boolean chatbot){BigDecimal cost=model.getCostPerThousandTokens().multiply(BigDecimal.valueOf(tokens)).divide(BigDecimal.valueOf(1000),6,java.math.RoundingMode.HALF_UP);usageRepository.save(new AiUsageLog(model.getId(),chatbot?"CLIENT_CHATBOT":"CLIENT_RECOMMENDATION",1,tokens,cost,outcome));}
	private String clean(String value){if(value==null)return "non précisé";String normalized=value.replaceAll("[\\r\\n]+"," ");return normalized.substring(0,Math.min(normalized.length(),1000));}
	private Map<String,String> demoResponse(ClientAiRequest request,Map<String,Object> profile,boolean chatbot) {
		String content=chatbot?demoChat(request,profile):demoRecommendation(request,profile);
		return Map.of("content",content,"source","DEMO");
	}
	private String demoRecommendation(ClientAiRequest request,Map<String,Object> profile) {
		String goal=clean(request.goal());
		if("non précisé".equals(goal)) goal=clean(String.valueOf(profile.getOrDefault("goals","non précisé")));
		String level=clean(String.valueOf(profile.getOrDefault("fitnessLevel","non précisé")));
		return "Suggestion de démonstration — aucune IA externe n’est configurée.\n\n"
				+"Objectif indiqué : "+goal+". Niveau du profil : "+level+".\n\n"
				+"• Commencez par 5 à 10 minutes d’échauffement doux.\n"
				+"• Choisissez 2 ou 3 exercices simples adaptés à votre niveau et réalisez-les sans douleur.\n"
				+"• Terminez par quelques minutes de retour au calme et notez vos sensations.\n"
				+"• Augmentez la durée ou la difficulté progressivement, une seule chose à la fois.\n\n"
				+"Cet exemple général n’est pas un programme personnalisé. Faites valider vos exercices et objectifs par votre coach; arrêtez en cas de douleur.";
	}
	private String demoChat(ClientAiRequest request,Map<String,Object> profile) {
		String goal=clean(request.goal());
		if("non précisé".equals(goal)) goal=clean(String.valueOf(profile.getOrDefault("goals","non précisé")));
		String level=clean(String.valueOf(profile.getOrDefault("fitnessLevel","non précisé")));
		return "Réponse de démonstration — aucun modèle IA externe n’est configuré.\n\n"
				+"Votre question : "+clean(request.prompt())+"\n\n"
				+"Pour votre objectif (« "+goal+" ») et votre niveau (« "+level+" »), commencez par une activité douce et adaptez l’effort à vos sensations. "
				+"Augmentez la charge ou la durée progressivement, et demandez à votre coach de valider les exercices adaptés à votre situation. "
				+"En cas de douleur ou de problème de santé, arrêtez l’exercice et demandez conseil à un professionnel.";
	}
}
