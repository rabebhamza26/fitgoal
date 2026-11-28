package com.example.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.backend.entity.CustomAccessRole;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.repository.AccessPolicyRepository;
import com.example.backend.repository.CustomAccessRoleRepository;
import com.example.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AccessControlServiceTest {

	@Mock
	private UserRepository users;

	@Mock
	private CustomAccessRoleRepository roles;

	@Mock
	private AccessPolicyRepository policies;

	private AccessControlService service;

	@BeforeEach
	void setUp() {
		service = new AccessControlService(users, roles, policies);
	}

	@Test
	void adminWithEmptyCustomRoleGetsDefaultAdminPermissions() {
		User admin = new User("Admin", "admin@example.com", "hash", Role.ADMIN);
		admin.assignCustomAccessRole(7L);
		when(users.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
		when(roles.findById(7L)).thenReturn(Optional.of(
				new CustomAccessRole("Admin", "Default admin", "", true)));

		List<String> authorities = service.authorities("admin@example.com", "ADMIN").stream()
				.map(authority -> authority.getAuthority())
				.toList();

		assertThat(authorities).contains("ROLE_ADMIN", "users:manage", "analytics:read", "roles:manage");
	}

	@Test
	void adminWithExplicitCustomPermissionsRemainsRestricted() {
		User admin = new User("Admin", "admin@example.com", "hash", Role.ADMIN);
		admin.assignCustomAccessRole(7L);
		when(users.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
		when(roles.findById(7L)).thenReturn(Optional.of(
				new CustomAccessRole("Analyst", "Read analytics", "analytics:read", true)));

		List<String> authorities = service.authorities("admin@example.com", "ADMIN").stream()
				.map(authority -> authority.getAuthority())
				.toList();

		assertThat(authorities).containsExactly("analytics:read");
	}
}
