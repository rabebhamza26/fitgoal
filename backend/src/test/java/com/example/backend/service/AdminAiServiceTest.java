package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import com.example.backend.dto.admin.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminAiServiceTest {
    @Mock AiModelRepository models;
    @Mock AiModuleSettingsRepository settings;
    @Mock AiConfigProfileRepository profiles;
    @Mock AiConfigRuleRepository rules;
    @Mock AiUsageLogRepository usage;
    @Mock AiConfigHistoryRepository history;
    @Mock AiCostAlertRepository alerts;
    @Mock AiSecretCipher cipher;
    @Mock JavaMailSender mail;
    @InjectMocks AdminAiService service;

    AiModuleSettings s = mock(AiModuleSettings.class);

    @BeforeEach void init() { when(settings.findById(1L)).thenReturn(Optional.of(s)); }

    @Test void deleteActiveModelReturns409() {
        when(s.getActiveModelId()).thenReturn(7L);
        status(HttpStatus.CONFLICT, () -> service.deleteModel(7L, "admin"));
    }
    @Test void deleteInactiveModelAudits() {
        AiModel m = mock(AiModel.class);
        when(m.getName()).thenReturn("gpt");
        when(models.findById(8L)).thenReturn(Optional.of(m));
        service.deleteModel(8L, "admin");
        verify(models).delete(m);
        verify(history).save(any(AiConfigHistory.class));
    }
    @Test void deleteUnknownModelReturns404() {
        when(models.findById(8L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.deleteModel(8L, "admin"));
    }
    @Test void revokeModelKey() {
        AiModel m = mock(AiModel.class);
        when(models.findById(1L)).thenReturn(Optional.of(m));
        service.revokeModelKey(1L, "admin");
        verify(m).revokeApiKey();
    }
    @Test void updateSettingsUnknownModelReturns404() {
        AiSettingsRequest r = mock(AiSettingsRequest.class);
        when(r.activeModelId()).thenReturn(99L);
        when(models.findById(99L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.updateSettings(r, "admin"));
    }
    @Test void deleteEconomyProfileInUseReturns409() {
        when(profiles.findById(3L)).thenReturn(Optional.of(mock(AiConfigProfile.class)));
        when(s.getEconomyProfileId()).thenReturn(3L);
        status(HttpStatus.CONFLICT, () -> service.deleteProfile(3L, "admin"));
    }
    @Test void testConnectionWithoutEndpointFails() {
        AiModel m = mock(AiModel.class);
        when(m.getId()).thenReturn(1L);
        when(m.getName()).thenReturn("gpt");
        when(m.getEndpointUrl()).thenReturn(null);
        when(models.findById(1L)).thenReturn(Optional.of(m));
        Map<String, Object> r = service.testConnection(1L, "admin");
        assertEquals(false, r.get("success"));
        assertEquals("Endpoint non configuré.", r.get("message"));
        verify(usage).save(any(AiUsageLog.class));
    }
    @Test void resetCountersDelegates() {
        service.resetCounters("admin");
        verify(s).resetCounters();
    }
    @Test void deleteOldLogsCountsDeleted() {
        AiUsageLog old = mock(AiUsageLog.class);
        when(old.getCreatedAt()).thenReturn(Instant.parse("2020-01-01T00:00:00Z"));
        AiUsageLog recent = mock(AiUsageLog.class);
        when(recent.getCreatedAt()).thenReturn(Instant.now());
        when(usage.findAll()).thenReturn(List.of(old, recent));
        assertEquals(1, service.deleteOldLogs(Instant.parse("2025-01-01T00:00:00Z"), "admin"));
        verify(usage).delete(old);
    }
    @Test void reportEscapesFormulas() {
        AiUsageLog l = mock(AiUsageLog.class);
        when(l.getCreatedAt()).thenReturn(Instant.now());
        when(l.getFeature()).thenReturn("=SUM(A1)");
        when(l.getModelId()).thenReturn(1L);
        when(l.getEstimatedCost()).thenReturn(BigDecimal.TEN);
        when(l.getOutcome()).thenReturn("SUCCESS");
        when(usage.findAllByCreatedAtAfterOrderByCreatedAtDesc(any(Instant.class))).thenReturn(List.of(l));
        String csv = new String(service.report(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"'=SUM(A1)\""));
    }
    @Test void monthlyCostAlertSendsMailAndMarksNotified() {
        AiUsageLog l = mock(AiUsageLog.class);
        when(l.getEstimatedCost()).thenReturn(BigDecimal.TEN);
        when(usage.findAllByCreatedAtAfterOrderByCreatedAtDesc(any(Instant.class))).thenReturn(List.of(l));
        AiCostAlert a = mock(AiCostAlert.class);
        when(a.isEnabled()).thenReturn(true);
        when(a.getMonthlyLimit()).thenReturn(new BigDecimal("5"));
        when(a.getEmail()).thenReturn("a@x.com");
        when(alerts.findAll()).thenReturn(List.of(a));
        service.checkMonthlyCostAlerts();
        verify(mail).send(any(SimpleMailMessage.class));
        verify(a).markNotified();
    }
    @Test void monthlyCostAlertBelowLimitDoesNothing() {
        when(usage.findAllByCreatedAtAfterOrderByCreatedAtDesc(any(Instant.class))).thenReturn(List.of());
        AiCostAlert a = mock(AiCostAlert.class);
        when(a.isEnabled()).thenReturn(true);
        when(a.getMonthlyLimit()).thenReturn(new BigDecimal("5"));
        when(alerts.findAll()).thenReturn(List.of(a));
        service.checkMonthlyCostAlerts();
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }
}