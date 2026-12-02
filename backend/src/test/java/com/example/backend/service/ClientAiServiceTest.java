package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.core.env.*;
import org.springframework.http.HttpStatus;
import com.example.backend.dto.client.ClientAiRequest;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClientAiServiceTest {
    @Mock AiModuleSettingsRepository settingsRepo;
    @Mock AiModelRepository modelRepo;
    @Mock AiUsageLogRepository usageRepo;
    @Mock ClientWorkspaceService workspace;
    @Mock AiSecretCipher cipher;
    @Mock Environment env;
    ClientAiService service;
    ClientAiRequest req = mock(ClientAiRequest.class);

    @BeforeEach void init() {
        service = new ClientAiService(settingsRepo, modelRepo, usageRepo, workspace, cipher, JsonMapper.builder().build(), env);
        when(workspace.profile("c@x.com")).thenReturn(Map.of("fitnessLevel", "débutant", "goals", "perdre du poids"));
        when(req.prompt()).thenReturn("Comment m'échauffer ?");
        when(req.goal()).thenReturn("endurance");
    }

    @Test void noSettingsInDemoModeReturnsDemoRecommendation() {
        when(env.acceptsProfiles(any(Profiles.class))).thenReturn(true);
        when(settingsRepo.findById(1L)).thenReturn(Optional.empty());
        Map<String, String> r = service.recommend("c@x.com", req);
        assertEquals("DEMO", r.get("source"));
        assertTrue(r.get("content").contains("endurance"));
    }
    @Test void noSettingsInDemoModeReturnsDemoChat() {
        when(env.acceptsProfiles(any(Profiles.class))).thenReturn(true);
        when(settingsRepo.findById(1L)).thenReturn(Optional.empty());
        assertTrue(service.chat("c@x.com", req).get("content").contains("Comment m'échauffer ?"));
    }
    @Test void noSettingsOutsideDemoReturns503() {
        when(env.acceptsProfiles(any(Profiles.class))).thenReturn(false);
        when(settingsRepo.findById(1L)).thenReturn(Optional.empty());
        status(HttpStatus.SERVICE_UNAVAILABLE, () -> service.recommend("c@x.com", req));
    }
    @Test void disabledFeatureReturns503() {
        AiModuleSettings s = mock(AiModuleSettings.class);
        when(s.isEnabled()).thenReturn(true);
        when(s.isChatbotEnabled()).thenReturn(false);
        when(settingsRepo.findById(1L)).thenReturn(Optional.of(s));
        status(HttpStatus.SERVICE_UNAVAILABLE, () -> service.chat("c@x.com", req));
    }
    @Test void missingActiveModelReturns503() {
        AiModuleSettings s = mock(AiModuleSettings.class);
        when(s.isEnabled()).thenReturn(true);
        when(s.isRecommendationsEnabled()).thenReturn(true);
        when(s.getActiveModelId()).thenReturn(null);
        when(settingsRepo.findById(1L)).thenReturn(Optional.of(s));
        status(HttpStatus.SERVICE_UNAVAILABLE, () -> service.recommend("c@x.com", req));
    }
    @Test void quotaReachedReturns429() {
        AiModuleSettings s = mock(AiModuleSettings.class);
        when(s.isEnabled()).thenReturn(true);
        when(s.isRecommendationsEnabled()).thenReturn(true);
        when(s.getActiveModelId()).thenReturn(1L);
        when(s.getRequestsPerDay()).thenReturn(5);
        when(settingsRepo.findById(1L)).thenReturn(Optional.of(s));
        AiModel m = mock(AiModel.class);
        when(m.isEnabled()).thenReturn(true);
        when(m.getEndpointUrl()).thenReturn("http://localhost:1/v1");
        when(modelRepo.findById(1L)).thenReturn(Optional.of(m));
        AiUsageLog l = mock(AiUsageLog.class);
        when(l.getRequests()).thenReturn(5);
        when(usageRepo.findAllByCreatedAtAfterOrderByCreatedAtDesc(any())).thenReturn(List.of(l));
        status(HttpStatus.TOO_MANY_REQUESTS, () -> service.recommend("c@x.com", req));
    }
}