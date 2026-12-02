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
class AdminAccessServiceTest {
    @Mock CustomAccessRoleRepository roles;
    @Mock PermissionDefinitionRepository permissions;
    @Mock AccessPolicyRepository policies;
    @Mock RoleAssignmentAuditRepository audit;
    @Mock UserRepository users;
    @InjectMocks AdminAccessService service;

    private AccessRoleRequest roleRequest(String keys) {
        AccessRoleRequest r = mock(AccessRoleRequest.class);
        when(r.name()).thenReturn(" Admin ");
        when(r.description()).thenReturn("d");
        when(r.permissionKeys()).thenReturn(keys);
        when(r.active()).thenReturn(true);
        return r;
    }

    @Test void createRoleUnknownPermissionReturns400() {
        when(permissions.findByKey(anyString())).thenReturn(Optional.empty());
        when(permissions.findByKey("inconnue:x")).thenReturn(Optional.empty());
        status(HttpStatus.BAD_REQUEST, () -> service.createRole(roleRequest("inconnue:x")));
    }
    @Test void createRoleNormalizesKeys() {
        when(permissions.findByKey(anyString())).thenReturn(Optional.of(mock(PermissionDefinition.class)));
        when(roles.save(any(CustomAccessRole.class))).thenAnswer(i -> i.getArgument(0));
        CustomAccessRole r = service.createRole(roleRequest("users:manage, users:manage ,analytics:read"));
        assertEquals("Admin", r.getName());
        assertEquals("users:manage,analytics:read", r.getPermissionKeys());
    }
    @Test void deleteRoleStillAssignedReturns409() {
        User u = new User("A", "a@x.com", "h", Role.CLIENT, UserStatus.ACTIVE);
        u.assignCustomAccessRole(5L);
        when(users.findAll()).thenReturn(List.of(u));
        status(HttpStatus.CONFLICT, () -> service.deleteRole(5L));
    }
    @Test void deleteUnusedRoleWorks() {
        CustomAccessRole role = new CustomAccessRole("R", "d", "users:manage", true);
        when(users.findAll()).thenReturn(List.of());
        when(roles.findById(5L)).thenReturn(Optional.of(role));
        service.deleteRole(5L);
        verify(roles).delete(role);
    }
    @Test void assignDisabledRoleReturns409() {
        when(users.findById(1L)).thenReturn(Optional.of(new User("A", "a@x.com", "h", Role.CLIENT, UserStatus.ACTIVE)));
        when(roles.findById(2L)).thenReturn(Optional.of(new CustomAccessRole("R", "d", "users:manage", false)));
        status(HttpStatus.CONFLICT, () -> service.assign(1L, 2L, "admin"));
    }
    @Test void assignActiveRoleAudits() {
        User u = new User("A", "a@x.com", "h", Role.CLIENT, UserStatus.ACTIVE);
        when(users.findById(1L)).thenReturn(Optional.of(u));
        when(roles.findById(2L)).thenReturn(Optional.of(new CustomAccessRole("R", "d", "users:manage", true)));
        service.assign(1L, 2L, "admin");
        assertEquals(2L, u.getCustomAccessRoleId());
        verify(audit).save(any(RoleAssignmentAudit.class));
    }
    @Test void revokeWithoutCustomRoleReturns409() {
        when(users.findById(1L)).thenReturn(Optional.of(new User("A", "a@x.com", "h", Role.CLIENT, UserStatus.ACTIVE)));
        status(HttpStatus.CONFLICT, () -> service.revoke(1L, "admin"));
    }
    @Test void userNotFoundReturns404() {
        when(users.findById(9L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.assignBase(9L, mock(AssignBaseRoleRequest.class), "admin"));
    }
    @Test void deletePermissionInUseReturns409() {
        PermissionDefinition p = mock(PermissionDefinition.class);
        when(p.getKey()).thenReturn("users:manage");
        when(permissions.findById(1L)).thenReturn(Optional.of(p));
        when(roles.findAll()).thenReturn(List.of(new CustomAccessRole("R", "d", "users:manage", true)));
        status(HttpStatus.CONFLICT, () -> service.deletePermission(1L));
    }
    @Test void deletePermissionNotFoundReturns404() {
        when(permissions.findById(1L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.deletePermission(1L));
    }
    @Test void exportMatrixProducesCsvWithBom() {
        when(roles.findAll()).thenReturn(List.of(new CustomAccessRole("Admin", "d", "users:manage", true)));
        when(permissions.findByKey("users:manage")).thenReturn(Optional.empty());
        String csv = new String(service.exportMatrix(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFFrole,permission,description"));
        assertTrue(csv.contains("\"Admin\",\"users:manage\",\"\""));
    }
    @Test void standardTemplateCreatesMissingRoles() {
        when(permissions.findByKey(anyString())).thenReturn(Optional.of(mock(PermissionDefinition.class)));
        when(roles.findAll()).thenReturn(List.of());
        service.standardTemplate();
        verify(roles, times(6)).save(any(CustomAccessRole.class));
    }
    @Test void deletePolicyNotFoundReturns404() {
        when(policies.findById(1L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.deletePolicy(1L));
    }
}