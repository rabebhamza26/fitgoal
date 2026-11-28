package com.example.backend.controller;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.dto.admin.AdminOverviewResponse;
import com.example.backend.service.AccessControlService;
import com.example.backend.service.AdminUserService;

@RestController
@RequestMapping("/api/admin/overview")
public class AdminOverviewController {

	private final AdminUserService adminUserService;
	private final AccessControlService accessControlService;

	public AdminOverviewController(AdminUserService adminUserService, AccessControlService accessControlService) {
		this.adminUserService = adminUserService;
		this.accessControlService = accessControlService;
	}

	@GetMapping
	public AdminOverviewResponse overview(@AuthenticationPrincipal String email) {
		AdminOverviewResponse overview = adminUserService.getOverview();
		boolean canReadUserDetails = accessControlService.authorities(email, "ADMIN").stream()
				.map(SimpleGrantedAuthority::getAuthority)
				.anyMatch(authority -> authority.equals("ROLE_ADMIN") || authority.equals("users:manage"));
		if (canReadUserDetails) return overview;
		return new AdminOverviewResponse(overview.totalUsers(), overview.activeUsers(), overview.pendingUsers(),
				overview.suspendedUsers(), overview.activeCoaches(), overview.pendingCoachRequests(),
				overview.monthlyRegistrations(), overview.roleDistribution(), List.of());
	}
}
