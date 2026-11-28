package com.example.backend.dto.admin;

import java.util.List;

public record AdminOverviewResponse(
		long totalUsers,
		long activeUsers,
		long pendingUsers,
		long suspendedUsers,
		long activeCoaches,
		long pendingCoachRequests,
		List<MonthlyRegistration> monthlyRegistrations,
		List<RoleDistribution> roleDistribution,
		List<AdminUserResponse> recentUsers) {

	public record MonthlyRegistration(int year, int month, long count) {
	}

	public record RoleDistribution(String role, long count) {
	}
}
