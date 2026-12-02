package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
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
import com.example.backend.dto.coach.CoachProfileRequest;
import com.example.backend.dto.coach.CoachRecordRequest;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CoachWorkspaceServiceTest {
    @Mock CoachWorkspaceRepository records;
    @Mock UserRepository users;
    @Mock JavaMailSender mailSender;
    CoachWorkspaceService service;
    User coach = new User("Coach", "coach@x.com", "h", Role.COACH, UserStatus.ACTIVE);

    @BeforeEach void init() {
        service = new CoachWorkspaceService(records, users, JsonMapper.builder().build(), mailSender, "http://localhost:5175/");
        when(users.findByEmail("coach@x.com")).thenReturn(Optional.of(coach));
        when(records.save(any(CoachWorkspaceRecord.class))).thenAnswer(i -> i.getArgument(0));
    }
    private CoachRecordRequest req(String title, String clientEmail, String status) {
        CoachRecordRequest r = mock(CoachRecordRequest.class);
        when(r.title()).thenReturn(title);
        when(r.clientEmail()).thenReturn(clientEmail);
        when(r.status()).thenReturn(status);
        return r;
    }

    @Test void profileOfClientReturns403() {
        when(users.findByEmail("c@x.com")).thenReturn(Optional.of(new User("C", "c@x.com", "h", Role.CLIENT, UserStatus.ACTIVE)));
        status(HttpStatus.FORBIDDEN, () -> service.profile("c@x.com"));
    }
    @Test void blankPrincipalReturns401() {
        status(HttpStatus.UNAUTHORIZED, () -> service.profile(" "));
    }
    @Test void profileReturnsCoachData() {
        assertEquals("Coach", service.profile("coach@x.com").get("name"));
    }
    @Test void updateProfileTrimsOptionalFields() {
        CoachProfileRequest request = mock(CoachProfileRequest.class);
        when(request.name()).thenReturn("  Nouveau coach  ");
        when(request.phone()).thenReturn("  0123  ");
        when(request.specialties()).thenReturn("  Force  ");
        when(request.credentials()).thenReturn("  Diplôme  ");

        Map<String, Object> result = service.updateProfile("coach@x.com", request);

        assertEquals("Nouveau coach", result.get("name"));
        assertEquals("0123", result.get("phone"));
        assertEquals("Force", result.get("specialties"));
        assertEquals("Diplôme", result.get("credentials"));
    }
    @Test void unknownResourceReturns404() {
        status(HttpStatus.NOT_FOUND, () -> service.list("coach@x.com", "nope", null, null));
    }
    @Test void listFiltersBySearchAndClientEmail() {
        CoachWorkspaceRecord matching = new CoachWorkspaceRecord(
                "coach@x.com", "clients", "client@x.com", "Fitness plan", null, "ACTIVE", "{}");
        CoachWorkspaceRecord other = new CoachWorkspaceRecord(
                "coach@x.com", "clients", "other@x.com", "Nutrition plan", null, "ACTIVE", "{}");
        when(records.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc("coach@x.com", "clients"))
                .thenReturn(List.of(matching, other));

        List<Map<String, Object>> results = service.list("coach@x.com", "clients", " fitness ", "CLIENT@X.COM");

        assertEquals(1, results.size());
        assertEquals("client@x.com", results.get(0).get("clientEmail"));
    }
    @Test void createClientWithoutEmailReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.create("coach@x.com", "clients", req("C", null, null)));
    }
    @Test void createDuplicateClientReturns409() {
        when(records.existsByCoachEmailAndResourceAndClientEmailIgnoreCase("coach@x.com", "clients", "c@x.com")).thenReturn(true);
        status(HttpStatus.CONFLICT, () -> service.create("coach@x.com", "clients", req("C", " C@x.com ", null)));
    }
    @Test void createSessionForUnknownClientReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.create("coach@x.com", "sessions", req("S", "ghost@x.com", null)));
    }
    @Test void createInvitationSendsMailAndMarksSent() {
        Map<String, Object> r = service.create("coach@x.com", "invitations", req("Invite", "c@x.com", null));
        verify(mailSender).send(any(SimpleMailMessage.class));
        assertEquals("SENT", r.get("status"));
        @SuppressWarnings("unchecked") Map<String, Object> d = (Map<String, Object>) r.get("details");
        assertTrue(String.valueOf(d.get("invitationUrl")).startsWith("http://localhost:5175/inscription?invitation="));
    }
    @Test void createMessageSendsToTheSelectedClient() {
        CoachRecordRequest request = req("Conseil", "c@x.com", null);
        when(request.details()).thenReturn(Map.of("content", "Hydratez-vous."));
        when(records.existsByCoachEmailAndResourceAndClientEmailIgnoreCase("coach@x.com", "clients", "c@x.com"))
                .thenReturn(true);

        Map<String, Object> result = service.create("coach@x.com", "messages", request);

        assertEquals("Conseil", result.get("title"));
        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        assertEquals("c@x.com", messageCaptor.getValue().getTo()[0]);
    }
    @Test void invalidStatusReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.create("coach@x.com", "exercises", req("E", null, "pas valide!")));
    }
    @Test void duplicateUnsupportedResourceReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.duplicate("coach@x.com", "clients", 1L));
    }
    @Test void duplicateProgramCreatesDraftCopy() {
        CoachWorkspaceRecord orig = new CoachWorkspaceRecord("coach@x.com", "programs", null, "Prog", null, "ACTIVE", "{}");
        when(records.findByIdAndCoachEmailAndResource(1L, "coach@x.com", "programs")).thenReturn(Optional.of(orig));
        Map<String, Object> r = service.duplicate("coach@x.com", "programs", 1L);
        assertEquals("Prog (copie)", r.get("title"));
        assertEquals("DRAFT", r.get("status"));
    }
    @Test void updateInvitationPreservesItsTokenAndLink() {
        Instant expiry = Instant.now().plusSeconds(600);
        CoachWorkspaceRecord invitation = new CoachWorkspaceRecord(
                "coach@x.com", "invitations", "c@x.com", "Ancien", null, "PENDING", "{}", "tok", expiry);
        when(records.findByIdAndCoachEmailAndResource(2L, "coach@x.com", "invitations"))
                .thenReturn(Optional.of(invitation));
        CoachRecordRequest request = req("Nouveau", "c@x.com", "PENDING");
        when(request.details()).thenReturn(Map.of("message", "Mise à jour"));

        Map<String, Object> result = service.update("coach@x.com", "invitations", 2L, request);

        assertEquals("Nouveau", result.get("title"));
        @SuppressWarnings("unchecked") Map<String, Object> details = (Map<String, Object>) result.get("details");
        assertTrue(String.valueOf(details.get("invitationUrl")).endsWith("invitation=tok"));
        assertEquals(expiry.toString(), details.get("expiresAt"));
    }
    @Test void deleteNotFoundReturns404() {
        when(records.findByIdAndCoachEmailAndResource(anyLong(), anyString(), anyString())).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.delete("coach@x.com", "exercises", 1L));
    }
    private CoachWorkspaceRecord invitation(Instant expires, String status) {
        return new CoachWorkspaceRecord("coach@x.com", "invitations", "c@x.com", "I", null, status, "{}", "tok", expires);
    }
    @Test void validateInvitationExpiredReturns410() {
        when(records.findByResourceAndInviteToken("invitations", "tok")).thenReturn(Optional.of(invitation(Instant.now().minusSeconds(60), "SENT")));
        status(HttpStatus.GONE, () -> service.validateInvitation("tok", "c@x.com"));
    }
    @Test void validateInvitationAlreadyUsedReturns409() {
        when(records.findByResourceAndInviteToken("invitations", "tok")).thenReturn(Optional.of(invitation(Instant.now().plusSeconds(600), "ACCEPTED")));
        status(HttpStatus.CONFLICT, () -> service.validateInvitation("tok", "c@x.com"));
    }
    @Test void validateInvitationWrongEmailReturns403() {
        when(records.findByResourceAndInviteToken("invitations", "tok")).thenReturn(Optional.of(invitation(Instant.now().plusSeconds(600), "SENT")));
        status(HttpStatus.FORBIDDEN, () -> service.validateInvitation("tok", "autre@x.com"));
    }
    @Test void validateInvitationMissingTokenReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.validateInvitation(" ", "c@x.com"));
    }
    @Test void validateInvitationOkReturnsCoachEmail() {
        when(records.findByResourceAndInviteToken("invitations", "tok")).thenReturn(Optional.of(invitation(Instant.now().plusSeconds(600), "SENT")));
        assertEquals("coach@x.com", service.validateInvitation("tok", "C@x.com"));
    }
    @Test void acceptInvitationCreatesClientRecord() {
        CoachWorkspaceRecord inv = invitation(Instant.now().plusSeconds(600), "SENT");
        when(records.findByResourceAndInviteToken("invitations", "tok")).thenReturn(Optional.of(inv));
        service.acceptInvitation("tok", new User("Client", "c@x.com", "h", Role.CLIENT, UserStatus.ACTIVE));
        assertEquals("ACCEPTED", inv.getStatus());
        verify(records).save(argThat(r -> "clients".equals(r.getResource())));
    }
    @Test void deactivateSuspendsCoach() {
        service.deactivate("coach@x.com");
        assertEquals(UserStatus.SUSPENDED, coach.getStatus());
    }
    @Test void summaryWithoutDataReturnsZeros() {
        Map<String, Object> s = service.summary("coach@x.com");
        assertEquals(0.0, s.get("retentionRate"));
        assertEquals(0, s.get("attendanceRate"));
    }
    @Test void summaryCalculatesRetentionRevenueAndAttendanceFromActiveRecords() {
        CoachWorkspaceRecord active = new CoachWorkspaceRecord(
                "coach@x.com", "subscriptions", null, "Mensuel", null, "ACTIVE", "{\"price\":\"30\",\"durationDays\":30}");
        CoachWorkspaceRecord cancelled = new CoachWorkspaceRecord(
                "coach@x.com", "subscriptions", null, "Annuel", null, "CANCELLED", "{\"price\":\"120\"}");
        CoachWorkspaceRecord attendance = new CoachWorkspaceRecord(
                "coach@x.com", "metrics", null, "Présence", null, "ACTIVE", "{\"measurement\":\"assiduité\",\"value\":\"80\"}");
        when(records.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc("coach@x.com", "subscriptions"))
                .thenReturn(List.of(active, cancelled));
        when(records.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc("coach@x.com", "metrics"))
                .thenReturn(List.of(attendance));

        Map<String, Object> result = service.summary("coach@x.com");

        assertEquals(50.0, result.get("retentionRate"));
        assertEquals(new java.math.BigDecimal("30.00"), result.get("estimatedMonthlyRevenue"));
        assertEquals(new java.math.BigDecimal("80.0"), result.get("attendanceRate"));
    }
}