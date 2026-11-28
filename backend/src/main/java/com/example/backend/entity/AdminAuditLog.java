package com.example.backend.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "admin_audit_logs", indexes = {
		@Index(name = "idx_admin_audit_subject_time", columnList = "subject_user_id, occurred_at")
})
public class AdminAuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "actor_email", nullable = false, length = 254)
	private String actorEmail;

	@Column(name = "subject_user_id", nullable = false)
	private Long subjectUserId;

	@Column(nullable = false, length = 60)
	private String action;

	@Column(length = 500)
	private String details;

	@Column(name = "occurred_at", nullable = false, updatable = false)
	private Instant occurredAt;

	protected AdminAuditLog() {
	}

	public AdminAuditLog(String actorEmail, Long subjectUserId, String action, String details) {
		this.actorEmail = actorEmail;
		this.subjectUserId = subjectUserId;
		this.action = action;
		this.details = details;
	}

	@PrePersist
	void setOccurredAt() {
		if (occurredAt == null) {
			occurredAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public String getActorEmail() {
		return actorEmail;
	}

	public Long getSubjectUserId() {
		return subjectUserId;
	}

	public String getAction() {
		return action;
	}

	public String getDetails() {
		return details;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}
}
