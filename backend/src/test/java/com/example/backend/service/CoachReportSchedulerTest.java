package com.example.backend.service;

import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CoachReportSchedulerTest {
    @Mock CoachWorkspaceRepository records;
    @Mock UserRepository users;
    @Mock JavaMailSender mail;
    CoachReportScheduler scheduler;
    User coach = new User("Coach", "coach@x.com", "h", Role.COACH, UserStatus.ACTIVE);

    @BeforeEach void init() {
        scheduler = new CoachReportScheduler(records, users, mail, JsonMapper.builder().build());
        when(users.findByEmail("coach@x.com")).thenReturn(Optional.of(coach));
    }
    private void report(String json) {
        when(records.findAllByResourceAndStatus("reports", "ACTIVE"))
                .thenReturn(List.of(new CoachWorkspaceRecord("coach@x.com", "reports", null, "Rapport", "résumé", "ACTIVE", json)));
    }

    @Test void weeklyReportIsSent() {
        report("{\"frequency\":\"Hebdomadaire\",\"metric\":\"assiduité\"}");
        scheduler.sendWeeklyReports();
        verify(mail).send(any(SimpleMailMessage.class));
    }
    @Test void monthlyJobIgnoresWeeklyReports() {
        report("{\"frequency\":\"Hebdomadaire\"}");
        scheduler.sendMonthlyReports();
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }
    @Test void monthlyReportIsSent() {
        report("{\"frequency\":\"Mensuel\"}");
        scheduler.sendMonthlyReports();
        verify(mail).send(any(SimpleMailMessage.class));
    }
    @Test void suspendedCoachGetsNothing() {
        coach.setStatus(UserStatus.SUSPENDED);
        report("{\"frequency\":\"Hebdomadaire\"}");
        scheduler.sendWeeklyReports();
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }
    @Test void malformedJsonIsIgnored() {
        report("{pas du json");
        Assertions.assertDoesNotThrow(() -> scheduler.sendWeeklyReports());
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }
    @Test void mailFailureDoesNotPropagate() {
        report("{\"frequency\":\"Hebdomadaire\"}");
        doThrow(new MailSendException("down")).when(mail).send(any(SimpleMailMessage.class));
        Assertions.assertDoesNotThrow(() -> scheduler.sendWeeklyReports());
    }
}