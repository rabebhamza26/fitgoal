package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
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
class AdminAnalyticsServiceTest {
    @Mock UserRepository users;
    @Mock BillingPaymentRepository payments;
    @Mock GlobalSubscriptionRepository subscriptions;
    @Mock AnalyticsDashboardRepository dashboards;
    @Mock ScheduledAnalyticsReportRepository schedules;
    @Mock AnalyticsAlertRepository alerts;
    @Mock JavaMailSender mail;
    @InjectMocks AdminAnalyticsService service;

    @Test void overviewUnknownPeriodReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.overview("DECADE"));
    }
    @Test void overviewReturnsKpis() {
        when(users.countByArchivedFalse()).thenReturn(10L);
        when(users.countByStatusAndArchivedFalse(UserStatus.ACTIVE)).thenReturn(8L);
        BillingPayment p = mock(BillingPayment.class);
        when(p.getStatus()).thenReturn("PAID");
        when(p.isArchived()).thenReturn(false);
        when(p.getPaidAt()).thenReturn(LocalDate.now(ZoneOffset.UTC).withDayOfYear(1)
                .atStartOfDay(ZoneOffset.UTC).toInstant());
        when(p.getAmount()).thenReturn(new BigDecimal("50"));
        when(p.getCustomerEmail()).thenReturn("c@x.com");
        when(payments.findAll()).thenReturn(List.of(p));
        Map<String, Object> m = service.overview("YEAR");
        assertEquals(10L, m.get("totalUsers"));
        assertEquals(new BigDecimal("50"), m.get("revenue"));
        assertEquals(1, m.get("paidPayments"));
        assertEquals("UNAVAILABLE", m.get("attendanceRate"));
    }
    @Test void rankingsGroupsByCoach() {
        BillingPayment p = mock(BillingPayment.class);
        when(p.getStatus()).thenReturn("PAID");
        when(p.getPaidAt()).thenReturn(LocalDate.now(ZoneOffset.UTC)
                .atStartOfDay(ZoneOffset.UTC).toInstant());
        when(p.getAmount()).thenReturn(BigDecimal.TEN);
        when(p.getCoachEmail()).thenReturn("coach@x.com");
        when(p.getCustomerEmail()).thenReturn("c@x.com");
        when(payments.findAll()).thenReturn(List.of(p));
        List<Map<String, Object>> r = service.rankings("DAY");
        assertEquals(1, r.size());
        assertEquals("coach@x.com", r.get(0).get("coachEmail"));
    }
    @Test void reportInvalidRangeReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.report(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 1, 1), "USERS"));
    }
    @Test void reportWithoutValidMetricReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.report(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1), "FOO"));
    }
    @Test void reportUsersCsv() {
        when(users.countByArchivedFalseAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any())).thenReturn(3L);
        String csv = new String(service.report(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1), "users"),
                java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.contains("USERS,3,2026-01-01,2026-02-01"));
    }
    @Test void createDashboardInvalidKpiReturns400() {
        AnalyticsDashboardRequest r = mock(AnalyticsDashboardRequest.class);
        when(r.kpis()).thenReturn("TOTAL_USERS,FOO");
        status(HttpStatus.BAD_REQUEST, () -> service.createDashboard(r));
    }
    @Test void createScheduleInvalidMetricReturns400() {
        ScheduledReportRequest r = mock(ScheduledReportRequest.class);
        when(r.metrics()).thenReturn("NOPE");
        status(HttpStatus.BAD_REQUEST, () -> service.createSchedule(r));
    }
    @Test void deleteDashboardNotFoundReturns404() {
        when(dashboards.findById(1L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.deleteDashboard(1L));
    }
    @Test void processDueReportsSendsMailAndMarksSent() {
        ScheduledAnalyticsReport s = mock(ScheduledAnalyticsReport.class);
        when(s.getMetrics()).thenReturn("USERS");
        when(s.getEmail()).thenReturn("a@x.com");
        when(s.getName()).thenReturn("Hebdo");
        when(schedules.findAllByEnabledTrueAndNextRunAtBefore(any(Instant.class))).thenReturn(List.of(s));
        service.processDueReports();
        verify(mail).send(any(SimpleMailMessage.class));
        verify(s).markSent();
    }
    @Test void evaluateAlertsTriggersWhenBelowThreshold() {
        AnalyticsAlert a = mock(AnalyticsAlert.class);
        when(a.isEnabled()).thenReturn(true);
        when(a.getMetric()).thenReturn("USERS");
        when(a.getComparison()).thenReturn("BELOW");
        when(a.getThreshold()).thenReturn(BigDecimal.ONE);
        when(a.getRecipient()).thenReturn("a@x.com");
        when(a.getName()).thenReturn("Peu d'utilisateurs");
        when(alerts.findAll()).thenReturn(List.of(a));
        service.evaluateAlerts();
        verify(mail).send(any(SimpleMailMessage.class));
        verify(a).markTriggered();
    }
    @Test void evaluateAlertsSkipsRecentlyTriggered() {
        AnalyticsAlert a = mock(AnalyticsAlert.class);
        when(a.isEnabled()).thenReturn(true);
        when(a.getLastTriggeredAt()).thenReturn(Instant.now());
        when(alerts.findAll()).thenReturn(List.of(a));
        service.evaluateAlerts();
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }
    @Test void scheduledMethodsDelegate() {
        service.scheduledReports();
        service.scheduledAlerts();
        verify(schedules).findAllByEnabledTrueAndNextRunAtBefore(any(Instant.class));
    }
}