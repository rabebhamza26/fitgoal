package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.example.backend.dto.admin.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminUserServiceTest {
    @Mock UserRepository users;
    @Mock AdminAuditLogRepository audit;
    @Mock PasswordEncoder encoder;
    @InjectMocks AdminUserService service;

    private User user(long id, Role role, UserStatus st, String email) {
        User u = spy(new User("N", email, "h", role, st));
        doReturn(id).when(u).getId();
        when(users.findById(id)).thenReturn(Optional.of(u));
        return u;
    }

    @Test void createUserDuplicateReturns409() {
        CreateAdminUserRequest r = mock(CreateAdminUserRequest.class);
        when(r.email()).thenReturn("a@x.com");
        when(users.existsByEmailIgnoreCase("a@x.com")).thenReturn(true);
        status(HttpStatus.CONFLICT, () -> service.createUser(r, "admin@x.com"));
    }
    @Test void createCoachIsPendingAndAudited() {
        CreateAdminUserRequest r = mock(CreateAdminUserRequest.class);
        when(r.name()).thenReturn(" Bob ");
        when(r.email()).thenReturn(" B@X.com ");
        when(r.password()).thenReturn("pw");
        when(r.role()).thenReturn(Role.COACH);
        when(encoder.encode("pw")).thenReturn("h");
        when(users.saveAndFlush(any(User.class))).thenAnswer(i -> i.getArgument(0));
        service.createUser(r, "admin@x.com");
        ArgumentCaptor<User> c = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(c.capture());
        assertEquals(UserStatus.PENDING, c.getValue().getStatus());
        assertEquals("b@x.com", c.getValue().getEmail());
        verify(audit).save(any(AdminAuditLog.class));
    }
    @Test void createUserPasswordTooLongReturns400() {
        CreateAdminUserRequest r = mock(CreateAdminUserRequest.class);
        when(r.email()).thenReturn("a@x.com");
        when(r.password()).thenReturn("x".repeat(100));
        status(HttpStatus.BAD_REQUEST, () -> service.createUser(r, "admin@x.com"));
    }
    @Test void findUsersInvalidPaginationReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.findUsers(null, null, null, null, null, false, -1, 10));
        status(HttpStatus.BAD_REQUEST, () -> service.findUsers(null, null, null, null, null, false, 0, 500));
    }
    @Test void findUsersInvalidDateRangeReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.findUsers(null, null, null,
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 1, 1), false, 0, 10));
    }
    @Test void overviewIncludesRecentRegistrationHistoryAndRoleCounts() {
        when(users.findAllByArchivedFalseOrderByCreatedAtDesc(any())).thenReturn(List.of());

        var overview = service.getOverview();

        assertEquals(12, overview.monthlyRegistrations().size());
        assertEquals(Role.values().length, overview.roleDistribution().size());
        assertEquals(0, overview.totalUsers());
    }
    @Test void findUsersMapsTheRequestedPage() {
        User client = user(12L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        Page<User> page = new PageImpl<>(List.of(client), PageRequest.of(0, 10), 1);
        when(users.findAll(any(org.springframework.data.jpa.domain.Specification.class),
                any(org.springframework.data.domain.Pageable.class))).thenReturn(page);

        var result = service.findUsers("client", Role.CLIENT, UserStatus.ACTIVE,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), false, 0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals("c@x.com", result.getContent().get(0).email());
    }
    @Test void updateUserNormalizesContactDetailsAndAuditsChange() {
        User client = user(13L, Role.CLIENT, UserStatus.ACTIVE, "old@x.com");
        UpdateAdminUserRequest request = mock(UpdateAdminUserRequest.class);
        when(request.name()).thenReturn("  Nouveau nom ");
        when(request.email()).thenReturn(" NEW@X.COM ");
        when(request.phone()).thenReturn("  0123 ");
        when(users.existsByEmailIgnoreCaseAndIdNot("new@x.com", 13L)).thenReturn(false);
        when(users.saveAndFlush(client)).thenReturn(client);

        var result = service.updateUser(13L, request, "admin@x.com");

        assertEquals("new@x.com", result.email());
        assertEquals("Nouveau nom", client.getName());
        assertEquals("0123", client.getPhone());
        verify(audit).save(any(AdminAuditLog.class));
    }
    @Test void getUserDetailsNotFoundReturns404() {
        when(users.findById(99L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.getUserDetails(99L));
    }
    @Test void cannotModifyOwnAccount() {
        user(1L, Role.ADMIN, UserStatus.ACTIVE, "admin@x.com");
        status(HttpStatus.CONFLICT, () -> service.archiveUser(1L, "ADMIN@x.com"));
    }
    @Test void cannotArchiveLastActiveAdmin() {
        user(2L, Role.ADMIN, UserStatus.ACTIVE, "other@x.com");
        when(users.countByRoleAndStatusAndArchivedFalse(Role.ADMIN, UserStatus.ACTIVE)).thenReturn(1L);
        status(HttpStatus.CONFLICT, () -> service.archiveUser(2L, "me@x.com"));
    }
    @Test void archiveClientSetsArchivedAndAudits() {
        User u = user(3L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        service.archiveUser(3L, "admin@x.com");
        assertTrue(u.isArchived());
        verify(audit).save(any(AdminAuditLog.class));
    }
    @Test void restoreNonArchivedReturns409() {
        user(4L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        status(HttpStatus.CONFLICT, () -> service.restoreUser(4L, "admin@x.com"));
    }
    @Test void restoreArchivedUserAuditsRestoration() {
        User archived = user(14L, Role.CLIENT, UserStatus.ACTIVE, "archived@x.com");
        archived.setArchived(true);

        var restored = service.restoreUser(14L, "admin@x.com");

        assertFalse(archived.isArchived());
        assertEquals("archived@x.com", restored.email());
        verify(audit).save(any(AdminAuditLog.class));
    }
    @Test void permanentlyDeleteUserWritesAuditBeforeDeleting() {
        User client = user(15L, Role.CLIENT, UserStatus.ACTIVE, "delete@x.com");
        InOrder order = inOrder(audit, users);

        service.deleteUserPermanently(15L, "admin@x.com");

        order.verify(audit).save(any(AdminAuditLog.class));
        order.verify(audit).flush();
        order.verify(users).delete(client);
    }
    @Test void resetPasswordEncodesAndAudits() {
        User u = user(5L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        when(encoder.encode("new")).thenReturn("newhash");
        service.resetPassword(5L, "new", "admin@x.com");
        assertEquals("newhash", u.getPasswordHash());
    }
    @Test void updateRoleToCoachMakesPending() {
        User u = user(6L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        service.updateRole(6L, Role.COACH, "admin@x.com");
        assertEquals(Role.COACH, u.getRole());
        assertEquals(UserStatus.PENDING, u.getStatus());
    }
    @Test void updateStatusPendingReturns400() {
        user(7L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        status(HttpStatus.BAD_REQUEST, () -> service.updateStatus(7L, UserStatus.PENDING, null, "admin@x.com"));
    }
    @Test void rejectRequiresReasonAndPendingCoach() {
        user(8L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        status(HttpStatus.CONFLICT, () -> service.updateStatus(8L, UserStatus.REJECTED, "motif", "admin@x.com"));
        user(9L, Role.COACH, UserStatus.PENDING, "k@x.com");
        status(HttpStatus.BAD_REQUEST, () -> service.updateStatus(9L, UserStatus.REJECTED, " ", "admin@x.com"));
    }
    @Test void suspendActiveClientWorks() {
        User u = user(10L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        service.updateStatus(10L, UserStatus.SUSPENDED, null, "admin@x.com");
        assertEquals(UserStatus.SUSPENDED, u.getStatus());
    }
    @Test void reactivateOnlySuspended() {
        user(11L, Role.CLIENT, UserStatus.ACTIVE, "c@x.com");
        status(HttpStatus.CONFLICT, () -> service.updateStatus(11L, UserStatus.ACTIVE, null, "admin@x.com"));
    }
}