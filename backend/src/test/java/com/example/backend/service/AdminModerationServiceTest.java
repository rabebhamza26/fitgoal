package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import com.example.backend.dto.admin.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminModerationServiceTest {
    @Mock ModerationReportRepository reports;
    @Mock ModerationTermRepository terms;
    @Mock UserRepository users;
    @Mock ModerationActionRepository actions;
    @InjectMocks AdminModerationService service;

    @Test void createRaisesSeverityWhenRuleMatches() {
        when(terms.findAllByOrderByKindAscValueAsc()).thenReturn(List.of(new ModerationTerm("RULE", "arnaque", "d")));
        when(reports.save(any(ModerationReport.class))).thenAnswer(i -> i.getArgument(0));
        ModerationReportRequest req = mock(ModerationReportRequest.class);
        when(req.contentBody()).thenReturn("Ceci est une ARNAQUE");
        when(req.severity()).thenReturn("LOW");
        when(req.reason()).thenReturn("spam");
        when(req.contentType()).thenReturn("COMMENT");
        ModerationReport r = service.create(req, "admin");
        assertEquals("HIGH", r.getSeverity());
        assertTrue(r.getReason().contains("Regle detectee: arnaque"));
        verify(actions).save(any(ModerationAction.class));
    }
    @Test void createWithoutRuleKeepsSeverity() {
        when(terms.findAllByOrderByKindAscValueAsc()).thenReturn(List.of());
        when(reports.save(any(ModerationReport.class))).thenAnswer(i -> i.getArgument(0));
        ModerationReportRequest req = mock(ModerationReportRequest.class);
        when(req.contentBody()).thenReturn("texte normal");
        when(req.severity()).thenReturn("LOW");
        when(req.reason()).thenReturn("r");
        assertEquals("LOW", service.create(req, "admin").getSeverity());
    }
    @Test void getNotFoundReturns404() {
        when(reports.findById(1L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.get(1L));
    }
    @Test void deleteTermNotFoundReturns404() {
        when(terms.existsById(5L)).thenReturn(false);
        status(HttpStatus.NOT_FOUND, () -> service.deleteTerm(5L));
    }
    @Test void deleteTermOk() {
        when(terms.existsById(5L)).thenReturn(true);
        service.deleteTerm(5L);
        verify(terms).deleteById(5L);
    }
    @Test void sanctionInvalidTypeReturns400() {
        when(reports.findById(1L)).thenReturn(Optional.of(mock(ModerationReport.class)));
        status(HttpStatus.BAD_REQUEST, () -> service.sanction(1L, "BAN", "admin"));
    }
    @Test void sanctionSuspendSuspendsAuthor() {
        ModerationReport rep = mock(ModerationReport.class);
        when(rep.getContentAuthor()).thenReturn("a@x.com");
        when(reports.findById(1L)).thenReturn(Optional.of(rep));
        User u = spy(new User("A", "a@x.com", "h", Role.CLIENT, UserStatus.ACTIVE));
        when(users.findByEmail("a@x.com")).thenReturn(Optional.of(u));
        service.sanction(1L, "SUSPEND", "admin");
        assertEquals(UserStatus.SUSPENDED, u.getStatus());
        verify(u).revokeSessions();
    }
    @Test void cleanClosedDeletesOnlyNonPending() {
        ModerationReport pending = mock(ModerationReport.class);
        when(pending.getStatus()).thenReturn("PENDING");
        ModerationReport closed = mock(ModerationReport.class);
        when(closed.getStatus()).thenReturn("RESOLVED");
        when(closed.getId()).thenReturn(2L);
        when(reports.findAll()).thenReturn(List.of(pending, closed));
        service.cleanClosed();
        verify(reports).delete(closed);
        verify(reports, never()).delete(pending);
    }
    @Test void statsCountsPending() {
        ModerationReport r = mock(ModerationReport.class);
        when(r.getStatus()).thenReturn("PENDING");
        when(r.getContentType()).thenReturn("COMMENT");
        when(r.getCreatedAt()).thenReturn(java.time.Instant.parse("2026-03-10T10:00:00Z"));
        when(reports.findAll()).thenReturn(List.of(r));
        Map<String, Object> s = service.stats();
        assertEquals(1, s.get("total"));
        assertEquals(1L, s.get("pending"));
    }
    @Test void exportCsvEscapesFormulas() {
        ModerationReport r = mock(ModerationReport.class);
        when(r.getId()).thenReturn(1L);
        when(r.getContentType()).thenReturn("COMMENT");
        when(r.getContentTitle()).thenReturn("=HYPERLINK(\"x\")");
        when(r.getReason()).thenReturn("r");
        when(r.getCategory()).thenReturn("c");
        when(r.getSeverity()).thenReturn("LOW");
        when(r.getStatus()).thenReturn("PENDING");
        when(r.getVisibility()).thenReturn("VISIBLE");
        when(r.getReportedBy()).thenReturn("admin");
        when(r.getCreatedAt()).thenReturn(java.time.Instant.now());
        when(reports.findAll(any(org.springframework.data.domain.Sort.class))).thenReturn(List.of(r));
        String csv = new String(service.exportCsv(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFFid,type"));
        assertTrue(csv.contains("\"'=HYPERLINK"));
    }
}