package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import com.example.backend.dto.coach.CoachAiGenerationRequest;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CoachAiGenerationServiceTest {
    @Mock AiModuleSettingsRepository settingsRepo;
    @Mock AiModelRepository modelRepo;
    @Mock AiUsageLogRepository usageRepo;
    @Mock CoachWorkspaceService workspace;
    @Mock AiSecretCipher cipher;
    CoachAiGenerationService service;
    CoachAiGenerationRequest req = mock(CoachAiGenerationRequest.class);
    AiModuleSettings s = mock(AiModuleSettings.class);
    AiModel model = mock(AiModel.class);
    HttpServer provider;

    @BeforeEach void init() {
        service = new CoachAiGenerationService(settingsRepo, modelRepo, usageRepo, workspace, cipher, JsonMapper.builder().build());
        when(settingsRepo.findById(1L)).thenReturn(Optional.of(s));
    }

    @Test void missingSettingsReturns503() {
        when(settingsRepo.findById(1L)).thenReturn(Optional.empty());
        status(HttpStatus.SERVICE_UNAVAILABLE, () -> service.generate("coach@x.com", req));
    }
    @Test void disabledGenerationReturns503() {
        when(s.isEnabled()).thenReturn(true);
        when(s.isCoachGenerationEnabled()).thenReturn(false);
        status(HttpStatus.SERVICE_UNAVAILABLE, () -> service.generate("coach@x.com", req));
    }
    @Test void unknownClientReturns400() {
        when(req.clientEmail()).thenReturn("x@x.com");
        when(workspace.list("coach@x.com", "clients", null, "x@x.com")).thenReturn(List.of());
        status(HttpStatus.BAD_REQUEST, () -> service.generate("coach@x.com", req));
    }
    @Test void quotaReachedReturns429() {
        when(s.isEnabled()).thenReturn(true);
        when(s.isCoachGenerationEnabled()).thenReturn(true);
        when(s.getRequestsPerDay()).thenReturn(1);
        AiUsageLog l = mock(AiUsageLog.class);
        when(l.getRequests()).thenReturn(1);
        when(usageRepo.findAllByCreatedAtAfterOrderByCreatedAtDesc(any())).thenReturn(List.of(l));
        status(HttpStatus.TOO_MANY_REQUESTS, () -> service.generate("coach@x.com", req));
    }
    @Test void noActiveModelReturns503() {
        when(s.isEnabled()).thenReturn(true);
        when(s.isCoachGenerationEnabled()).thenReturn(true);
        when(s.getRequestsPerDay()).thenReturn(10);
        when(s.getActiveModelId()).thenReturn(null);
        status(HttpStatus.SERVICE_UNAVAILABLE, () -> service.generate("coach@x.com", req));
    }

    @AfterEach void stopProvider() {
        if (provider != null) provider.stop(0);
    }

    private String startProvider(int responseCode, String responseBody) throws IOException {
        provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        provider.createContext("/", exchange -> {
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(responseCode, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        provider.start();
        return "http://127.0.0.1:" + provider.getAddress().getPort() + "/";
    }

    private void configureActiveModel(String endpoint) {
        when(s.isEnabled()).thenReturn(true);
        when(s.isCoachGenerationEnabled()).thenReturn(true);
        when(s.getRequestsPerDay()).thenReturn(10);
        when(s.getMaxTokensPerResponse()).thenReturn(500);
        when(s.getActiveModelId()).thenReturn(1L);
        when(usageRepo.findAllByCreatedAtAfterOrderByCreatedAtDesc(any())).thenReturn(List.of());
        when(modelRepo.findById(1L)).thenReturn(Optional.of(model));
        when(model.isEnabled()).thenReturn(true);
        when(model.getEndpointUrl()).thenReturn(endpoint);
        when(model.getModelCode()).thenReturn("coach-model");
        when(model.getId()).thenReturn(1L);
        when(model.getCostPerThousandTokens()).thenReturn(BigDecimal.ONE);
        when(model.encryptedKey()).thenReturn(null);
    }

    @Test void generationParsesOpenAiResponseAndLogsSuccess() throws IOException {
        configureActiveModel(startProvider(200,
                "{\"choices\":[{\"message\":{\"content\":\"Plan progressif\"}}],\"usage\":{\"total_tokens\":42}}"));

        assertEquals("Plan progressif", service.generate("coach@x.com",
                new CoachAiGenerationRequest(null, "programme", null, null, null)).get("content"));
        verify(usageRepo).save(argThat(log -> "SUCCESS".equals(log.getOutcome())));
    }

    @Test void generationSupportsTextOnlyProviderResponses() throws IOException {
        configureActiveModel(startProvider(200, "{\"output_text\":\"  Résultat prêt  \"}"));

        assertEquals("Résultat prêt", service.generate("coach@x.com",
                new CoachAiGenerationRequest(null, "séance", "force", "débutant", null)).get("content"));
    }

    @Test void providerFailureIsReportedAsBadGatewayAndLogged() throws IOException {
        configureActiveModel(startProvider(503, "{\"error\":\"unavailable\"}"));

        status(HttpStatus.BAD_GATEWAY, () -> service.generate("coach@x.com",
                new CoachAiGenerationRequest(null, "programme", null, null, null)));
        verify(usageRepo).save(argThat(log -> "FAILED".equals(log.getOutcome())));
    }

    @Test void invalidProviderSchemeIsReportedAsBadGateway() {
        configureActiveModel("ftp://provider.example/generate");

        status(HttpStatus.BAD_GATEWAY, () -> service.generate("coach@x.com",
                new CoachAiGenerationRequest(null, "programme", null, null, null)));
        verify(usageRepo).save(argThat(log -> "FAILED".equals(log.getOutcome())));
    }
}