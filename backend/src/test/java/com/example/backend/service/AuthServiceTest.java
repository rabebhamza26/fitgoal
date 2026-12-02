package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.example.backend.dto.*;
import com.example.backend.entity.*;
import com.example.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock CoachWorkspaceService coachWorkspace;
    @InjectMocks AuthService service;

    private RegisterRequest register(RegisterRequest.AccountType type, String email, String password) {
        RegisterRequest r = mock(RegisterRequest.class);
        when(r.name()).thenReturn(" Alice ");
        when(r.email()).thenReturn(email);
        when(r.password()).thenReturn(password);
        when(r.role()).thenReturn(type);
        return r;
    }
    private LoginRequest login(String email, String pwd) {
        LoginRequest l = mock(LoginRequest.class);
        when(l.email()).thenReturn(email);
        when(l.password()).thenReturn(pwd);
        return l;
    }
    private User user(Role role, UserStatus st) { return new User("A", "a@x.com", "hash", role, st); }

    @Test void registerClientSavesNormalizedUser() {
        when(users.existsByEmail("alice@x.com")).thenReturn(false);
        when(encoder.encode("secret")).thenReturn("hashed");
        when(users.saveAndFlush(any(User.class))).thenAnswer(i -> i.getArgument(0));
        User saved = service.register(register(RegisterRequest.AccountType.CLIENT, " ALICE@X.com ", "secret"));
        assertEquals("alice@x.com", saved.getEmail());
        assertEquals("Alice", saved.getName());
        assertEquals(Role.CLIENT, saved.getRole());
        assertEquals(UserStatus.ACTIVE, saved.getStatus());
    }
    @Test void registerDuplicateEmailReturns409() {
        when(users.existsByEmail("alice@x.com")).thenReturn(true);
        status(HttpStatus.CONFLICT, () -> service.register(register(RegisterRequest.AccountType.CLIENT, "alice@x.com", "pw")));
    }
    @Test void registerPasswordTooLongReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.register(register(RegisterRequest.AccountType.CLIENT, "alice@x.com", "x".repeat(73))));
    }
    @Test void registerCoachWithInviteReturns400() {
        RegisterRequest r = register(RegisterRequest.AccountType.COACH, "alice@x.com", "pw");
        when(r.inviteToken()).thenReturn("tok");
        status(HttpStatus.BAD_REQUEST, () -> service.register(r));
    }
    @Test void registerWithInviteAcceptsInvitation() {
        RegisterRequest r = register(RegisterRequest.AccountType.CLIENT, "alice@x.com", "pw");
        when(r.inviteToken()).thenReturn("tok");
        when(encoder.encode("pw")).thenReturn("h");
        when(users.saveAndFlush(any(User.class))).thenAnswer(i -> i.getArgument(0));
        service.register(r);
        verify(coachWorkspace).validateInvitation("tok", "alice@x.com");
        verify(coachWorkspace).acceptInvitation(eq("tok"), any(User.class));
    }
    @Test void authenticateSuccess() {
        User u = user(Role.CLIENT, UserStatus.ACTIVE);
        when(users.findByEmail("a@x.com")).thenReturn(Optional.of(u));
        when(encoder.matches("pw", "hash")).thenReturn(true);
        assertSame(u, service.authenticate(login("A@x.com", "pw")));
    }
    @Test void authenticateUnknownEmailReturns401() {
        when(users.findByEmail(anyString())).thenReturn(Optional.empty());
        status(HttpStatus.UNAUTHORIZED, () -> service.authenticate(login("a@x.com", "pw")));
    }
    @Test void authenticateWrongPasswordReturns401() {
        when(users.findByEmail("a@x.com")).thenReturn(Optional.of(user(Role.CLIENT, UserStatus.ACTIVE)));
        when(encoder.matches(any(), any())).thenReturn(false);
        status(HttpStatus.UNAUTHORIZED, () -> service.authenticate(login("a@x.com", "pw")));
    }
    @Test void authenticatePasswordTooLongReturns401() {
        status(HttpStatus.UNAUTHORIZED, () -> service.authenticate(login("a@x.com", "x".repeat(80))));
    }
    @Test void authenticateArchivedReturns403() {
        User u = user(Role.CLIENT, UserStatus.ACTIVE); u.setArchived(true);
        when(users.findByEmail("a@x.com")).thenReturn(Optional.of(u));
        when(encoder.matches(any(), any())).thenReturn(true);
        status(HttpStatus.FORBIDDEN, () -> service.authenticate(login("a@x.com", "pw")));
    }
    @Test void authenticateSuspendedReturns403() {
        when(users.findByEmail("a@x.com")).thenReturn(Optional.of(user(Role.CLIENT, UserStatus.SUSPENDED)));
        when(encoder.matches(any(), any())).thenReturn(true);
        status(HttpStatus.FORBIDDEN, () -> service.authenticate(login("a@x.com", "pw")));
    }
    @Test void authenticatePendingCoachIsActivated() {
        User u = user(Role.COACH, UserStatus.PENDING);
        when(users.findByEmail("a@x.com")).thenReturn(Optional.of(u));
        when(encoder.matches(any(), any())).thenReturn(true);
        assertEquals(UserStatus.ACTIVE, service.authenticate(login("a@x.com", "pw")).getStatus());
    }
    @Test void getAuthenticatedUserUnknownReturns401() {
        when(users.findByEmail(anyString())).thenReturn(Optional.empty());
        status(HttpStatus.UNAUTHORIZED, () -> service.getAuthenticatedUser("a@x.com"));
    }
}