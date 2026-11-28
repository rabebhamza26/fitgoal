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
@Table(name = "client_workspace_records", indexes = {
		@Index(name = "idx_client_record_owner_resource", columnList = "client_email, resource"),
		@Index(name = "idx_client_record_coach", columnList = "client_email, coach_email")
})
public class ClientWorkspaceRecord {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "client_email", nullable = false, length = 254)
	private String clientEmail;

	@Column(name = "coach_email", length = 254)
	private String coachEmail;

	@Column(name = "linked_record_id")
	private Long linkedRecordId;

	@Column(nullable = false, length = 40)
	private String resource;

	@Column(nullable = false, length = 180)
	private String title;

	@Column(length = 2000)
	private String summary;

	@Column(nullable = false, length = 32)
	private String status = "ACTIVE";

	@Column(name = "details_json", nullable = false, columnDefinition = "text")
	private String detailsJson = "{}";

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ClientWorkspaceRecord() {}

	public ClientWorkspaceRecord(String clientEmail, String coachEmail, Long linkedRecordId, String resource,
			String title, String summary, String status, String detailsJson) {
		this.clientEmail = clientEmail;
		this.coachEmail = coachEmail;
		this.linkedRecordId = linkedRecordId;
		this.resource = resource;
		this.title = title;
		this.summary = summary;
		this.status = status;
		this.detailsJson = detailsJson;
	}

	@PrePersist
	void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }

	@PreUpdate
	void onUpdate() { updatedAt = Instant.now(); }

	public Long getId() { return id; }
	public String getClientEmail() { return clientEmail; }
	public String getCoachEmail() { return coachEmail; }
	public Long getLinkedRecordId() { return linkedRecordId; }
	public String getResource() { return resource; }
	public String getTitle() { return title; }
	public String getSummary() { return summary; }
	public String getStatus() { return status; }
	public String getDetailsJson() { return detailsJson; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public void update(String coachEmail, Long linkedRecordId, String title, String summary, String status, String detailsJson) {
		this.coachEmail = coachEmail;
		this.linkedRecordId = linkedRecordId;
		this.title = title;
		this.summary = summary;
		this.status = status;
		this.detailsJson = detailsJson;
	}
}
