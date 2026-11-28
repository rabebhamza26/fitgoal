package com.example.backend.dto.admin;

import java.time.Instant;

import com.example.backend.entity.AdminAuditLog;

public record AdminAuditLogResponse(
		Long id,
		String actorEmail,
		String action,
		String details,
		Instant occurredAt) {

	public static AdminAuditLogResponse from(AdminAuditLog log) {
		return new AdminAuditLogResponse(
				log.getId(),
				log.getActorEmail(),
				log.getAction(),
				log.getDetails(),
				log.getOccurredAt());
	}
}
