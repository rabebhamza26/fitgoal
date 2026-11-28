package com.example.backend.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "coach_workspace_records", indexes = {
		@Index(name = "idx_coach_record_owner_resource", columnList = "coach_email, resource"),
		@Index(name = "idx_coach_record_owner_client", columnList = "coach_email, client_email")
})
public class CoachWorkspaceRecord {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "coach_email", nullable = false, length = 254)
	private String coachEmail;

	@Column(nullable = false, length = 32)
	private String resource;

	@Column(name = "client_email", length = 254)
	private String clientEmail;

	@Column(nullable = false, length = 180)
	private String title;

	@Column(length = 2000)
	private String summary;

	@Column(nullable = false, length = 32)
	private String status = "ACTIVE";

	@Column(name = "details_json", nullable = false, columnDefinition = "text")
	private String detailsJson = "{}";

	@Column(name = "invite_token", unique = true, length = 36)
	private String inviteToken;

	@Column(name = "invitation_expires_at")
	private Instant invitationExpiresAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected CoachWorkspaceRecord() {}

	public CoachWorkspaceRecord(String coachEmail, String resource, String clientEmail, String title,
			String summary, String status, String detailsJson) {
		this(coachEmail, resource, clientEmail, title, summary, status, detailsJson, null, null);
	}

	public CoachWorkspaceRecord(String coachEmail, String resource, String clientEmail, String title,
			String summary, String status, String detailsJson, String inviteToken, Instant invitationExpiresAt) {
		this.coachEmail = coachEmail;
		this.resource = resource;
		this.clientEmail = clientEmail;
		this.title = title;
		this.summary = summary;
		this.status = status;
		this.detailsJson = detailsJson;
		this.inviteToken = inviteToken;
		this.invitationExpiresAt = invitationExpiresAt;
	}

	@PrePersist
	void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }

	@PreUpdate
	void onUpdate() { updatedAt = Instant.now(); }

	public Long getId() { return id; }
	public String getCoachEmail() { return coachEmail; }
	public String getResource() { return resource; }
	public String getClientEmail() { return clientEmail; }
	public String getTitle() { return title; }
	public String getSummary() { return summary; }
	public String getStatus() { return status; }
	public String getDetailsJson() { return detailsJson; }
	public String getInviteToken() { return inviteToken; }
	public Instant getInvitationExpiresAt() { return invitationExpiresAt; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public void update(String clientEmail, String title, String summary, String status, String detailsJson) {
		this.clientEmail = clientEmail;
		this.title = title;
		this.summary = summary;
		this.status = status;
		this.detailsJson = detailsJson;
	}
}
