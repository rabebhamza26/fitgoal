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
import org.springframework.http.HttpStatus;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.example.backend.dto.client.ClientPasswordRequest;
import com.example.backend.dto.client.ClientProfileRequest;
import com.example.backend.dto.client.ClientRecordRequest;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClientWorkspaceServiceTest {
    @Mock UserRepository users;
    @Mock ClientWorkspaceRepository clientRecords;
    @Mock CoachWorkspaceRepository coachRecords;
    @Mock PasswordEncoder encoder;
    @Mock JavaMailSender mail;
    ClientWorkspaceService service;
    User client = spy(new User("Client", "c@x.com", "hash", Role.CLIENT, UserStatus.ACTIVE));
    User coach = new User("Coach", "coach@x.com", "h", Role.COACH, UserStatus.ACTIVE);

    @BeforeEach void init() {
        service = new ClientWorkspaceService(users, clientRecords, coachRecords, JsonMapper.builder().build(), encoder, mail);
        when(users.findByEmail("c@x.com")).thenReturn(Optional.of(client));
        when(users.findByEmail("coach@x.com")).thenReturn(Optional.of(coach));
        when(clientRecords.save(any(ClientWorkspaceRecord.class))).thenAnswer(i -> i.getArgument(0));
        when(coachRecords.save(any(CoachWorkspaceRecord.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test void anonymousUserReturns401() {
        status(HttpStatus.UNAUTHORIZED, () -> service.profile("anonymousUser"));
    }
    @Test void coachAccountCannotUseClientSpace() {
        when(users.findByEmail("k@x.com")).thenReturn(Optional.of(new User("K", "k@x.com", "h", Role.COACH, UserStatus.ACTIVE)));
        status(HttpStatus.FORBIDDEN, () -> service.profile("k@x.com"));
    }
    @Test void profileReturnsClientData() {
        assertEquals("c@x.com", service.profile("c@x.com").get("email"));
    }
    @Test void updateProfileNormalizesFieldsAndRevokesSessionsWhenEmailChanges() {
        when(users.findByEmail("new@x.com")).thenReturn(Optional.of(client));
        ClientProfileRequest request = new ClientProfileRequest(
                "  Nouveau nom  ", " NEW@X.COM ", "  0123  ", 30, null, null,
                "  Force  ", "  Débutant  ", null, null);

        Map<String, Object> result = service.updateProfile("c@x.com", request);

        assertEquals("new@x.com", result.get("email"));
        assertEquals("Nouveau nom", result.get("name"));
        assertEquals(true, result.get("reauthenticate"));
        assertEquals("0123", client.getPhone());
        verify(client).revokeSessions();
    }
    @Test void updateProfileRejectsAnEmailAlreadyOwnedByAnotherUser() {
        when(users.existsByEmailIgnoreCaseAndIdNot("taken@x.com", client.getId())).thenReturn(true);
        ClientProfileRequest request = new ClientProfileRequest(
                "Client", "taken@x.com", null, null, null, null, null, null, null, null);

        status(HttpStatus.CONFLICT, () -> service.updateProfile("c@x.com", request));
    }
    @Test void changePasswordWrongCurrentReturns401() {
        ClientPasswordRequest r = mock(ClientPasswordRequest.class);
        when(r.currentPassword()).thenReturn("bad");
        when(encoder.matches("bad", "hash")).thenReturn(false);
        status(HttpStatus.UNAUTHORIZED, () -> service.changePassword("c@x.com", r));
    }
    @Test void changePasswordTooLongReturns400() {
        ClientPasswordRequest r = mock(ClientPasswordRequest.class);
        when(r.currentPassword()).thenReturn("ok");
        when(r.newPassword()).thenReturn("x".repeat(80));
        when(encoder.matches("ok", "hash")).thenReturn(true);
        status(HttpStatus.BAD_REQUEST, () -> service.changePassword("c@x.com", r));
    }
    @Test void changePasswordSuccess() {
        ClientPasswordRequest r = mock(ClientPasswordRequest.class);
        when(r.currentPassword()).thenReturn("ok");
        when(r.newPassword()).thenReturn("newpass");
        when(encoder.matches("ok", "hash")).thenReturn(true);
        when(encoder.encode("newpass")).thenReturn("newhash");
        service.changePassword("c@x.com", r);
        assertEquals("newhash", client.getPasswordHash());
    }
    @Test void deactivateSuspendsAndRevokesSessions() {
        service.deactivate("c@x.com");
        assertEquals(UserStatus.SUSPENDED, client.getStatus());
        verify(client).revokeSessions();
    }
    @Test void unknownResourceReturns404() {
        status(HttpStatus.NOT_FOUND, () -> service.listRecords("c@x.com", "nope", null));
    }
    @Test void toggleFavoriteAddsWhenAbsent() {
        Map<String, Object> r = service.toggleFavorite("c@x.com", "coach@x.com");
        assertEquals(true, r.get("favorite"));
        verify(clientRecords).save(any(ClientWorkspaceRecord.class));
    }
    @Test void toggleFavoriteRemovesWhenPresent() {
        ClientWorkspaceRecord fav = new ClientWorkspaceRecord("c@x.com", "coach@x.com", null, "favorites", "Coach", "s", "ACTIVE", "{}");
        when(clientRecords.findAllByClientEmailAndResourceOrderByUpdatedAtDesc("c@x.com", "favorites")).thenReturn(List.of(fav));
        assertEquals(false, service.toggleFavorite("c@x.com", "coach@x.com").get("favorite"));
        verify(clientRecords).deleteAll(anyList());
    }
    @Test void toggleFavoriteUnknownCoachReturns404() {
        when(users.findByEmail("ghost@x.com")).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.toggleFavorite("c@x.com", "ghost@x.com"));
    }
    @Test void coachDirectoryAppliesSearchSpecialtyAndOfferPriceFilters() {
        coach.setSpecialties("Strength training");
        CoachWorkspaceRecord offer = new CoachWorkspaceRecord(
                "coach@x.com", "offers", null, "Coaching", null, "ACTIVE", "{\"price\":\"35\"}");
        when(users.findAllByRoleAndStatusAndArchivedFalse(Role.COACH, UserStatus.ACTIVE)).thenReturn(List.of(coach));
        when(coachRecords.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc("coach@x.com", "offers"))
                .thenReturn(List.of(offer));

        assertEquals(1, service.coaches("c@x.com", "strength", "training", new java.math.BigDecimal("40")).size());
        assertTrue(service.coaches("c@x.com", null, null, new java.math.BigDecimal("30")).isEmpty());
    }
    @Test void coachDetailsIncludesFavoriteState1() {
        when(clientRecords.existsByClientEmailAndResourceAndCoachEmail("c@x.com", "favorites", "coach@x.com"))
                .thenReturn(true);

        Map<String, Object> result = service.coachDetails("c@x.com", "coach@x.com");

        assertEquals(true, result.get("favorite"));
        assertEquals("Coach", result.get("name"));
    }
    @Test void sendEmptyMessageReturns4001() {
        status(HttpStatus.BAD_REQUEST, () -> service.sendMessage("c@x.com", "coach@x.com", "s", " "));
    }
    @Test void sendMessageSavesAndNotifies() {
        Map<String, Object> r = service.sendMessage("c@x.com", "coach@x.com", "Sujet", "Bonjour");
        assertEquals(true, r.get("notificationSent"));
        verify(mail).send(any(SimpleMailMessage.class));
    }
    @Test void sendMessageMailFailureKeepsMessage() {
        doThrow(new MailSendException("smtp down")).when(mail).send(any(SimpleMailMessage.class));
        Map<String, Object> r = service.sendMessage("c@x.com", "coach@x.com", null, "Bonjour");
        assertEquals(false, r.get("notificationSent"));
        assertEquals("Message de Client", r.get("title"));
    }
    @Test void clientCanMarkMessageReadAndDeleteIt() {
        CoachWorkspaceRecord message = new CoachWorkspaceRecord(
                "coach@x.com", "messages", "c@x.com", "Conseil", "Bonjour", "UNREAD", "{}");
        when(coachRecords.findByIdAndClientEmailAndResource(9L, "c@x.com", "messages"))
                .thenReturn(Optional.of(message));

        assertEquals("READ", service.markMessageRead("c@x.com", 9L, true).get("status"));
        service.deleteMessage("c@x.com", 9L);

        verify(coachRecords).delete(message);
    }
    @Test void subscribeToInactiveOfferReturns409() {
        CoachWorkspaceRecord offer = new CoachWorkspaceRecord("coach@x.com", "offers", null, "Offre", null, "DRAFT", "{}");
        when(coachRecords.findByIdAndCoachEmailAndResource(1L, "coach@x.com", "offers")).thenReturn(Optional.of(offer));
        status(HttpStatus.CONFLICT, () -> service.subscribe("c@x.com", "coach@x.com", 1L));
    }
    @Test void subscribeCreatesPendingSubscription() {
        CoachWorkspaceRecord offer = new CoachWorkspaceRecord("coach@x.com", "offers", null, "Offre", null, "ACTIVE", "{\"price\":\"20\"}");
        when(coachRecords.findByIdAndCoachEmailAndResource(1L, "coach@x.com", "offers")).thenReturn(Optional.of(offer));
        assertEquals("PENDING", service.subscribe("c@x.com", "coach@x.com", 1L).get("status"));
    }
    @Test void workoutProgressIsLinkedToTheAssignedProgram() {
        CoachWorkspaceRecord assignment = new CoachWorkspaceRecord(
                "coach@x.com", "assignments", "c@x.com", "Programme", null, "ACTIVE", "{}");
        when(coachRecords.findByIdAndClientEmailAndResource(5L, "c@x.com", "assignments"))
                .thenReturn(Optional.of(assignment));

        Map<String, Object> result = service.createWorkoutProgress("c@x.com", 5L, "Séance A", "  note  ", "COMPLETED");

        assertEquals("workout-progress", result.get("resource"));
        assertEquals("Séance A", result.get("title"));
        verify(clientRecords).save(argThat(record -> Long.valueOf(5L).equals(record.getLinkedRecordId())));
    }
    @Test void cancelSubscriptionNotFoundReturns404() {
        when(coachRecords.findByIdAndClientEmailAndResource(anyLong(), anyString(), anyString())).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.cancelSubscription("c@x.com", 1L));
    }
    @Test void createFavoritesRecordDirectlyReturns400() {
        var r = mock(com.example.backend.dto.client.ClientRecordRequest.class);
        when(r.title()).thenReturn("t");
        status(HttpStatus.BAD_REQUEST, () -> service.createRecord("c@x.com", "favorites", r));
    }
    @Test void clientRecordsCanBeCreatedUpdatedAndDeleted() {
        ClientRecordRequest create = new ClientRecordRequest("Repas", "  suivi  ", null, null, null, Map.of("kcal", 500));
        Map<String, Object> created = service.createRecord("c@x.com", "notes", create);
        assertEquals("ACTIVE", created.get("status"));
        assertEquals("Repas", created.get("title"));

        ClientWorkspaceRecord record = new ClientWorkspaceRecord(
                "c@x.com", null, null, "notes", "Repas", "suivi", "ACTIVE", "{\"kcal\":500}");
        when(clientRecords.findByIdAndClientEmailAndResource(4L, "c@x.com", "notes"))
                .thenReturn(Optional.of(record));
        ClientRecordRequest update = new ClientRecordRequest("Nouveau repas", null, null, null, "DONE", Map.of());
        Map<String, Object> updated = service.updateRecord("c@x.com", "notes", 4L, update);
        assertEquals("Nouveau repas", updated.get("title"));
        assertEquals("DONE", updated.get("status"));

        service.deleteRecord("c@x.com", "notes", 4L);
        verify(clientRecords).delete(record);
    }
}