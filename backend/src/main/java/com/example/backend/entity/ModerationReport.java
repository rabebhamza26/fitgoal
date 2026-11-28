package com.example.backend.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "moderation_reports")
public class ModerationReport {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
	@Column(name = "content_type", nullable = false, length = 24) private String contentType;
	@Column(name = "content_title", nullable = false, length = 180) private String contentTitle;
	@Column(name = "content_body", nullable = false, length = 10000) private String contentBody;
	@Column(name = "content_author", length = 254) private String contentAuthor;
	@Column(nullable = false, length = 500) private String reason;
	@Column(nullable = false, length = 30) private String category;
	@Column(nullable = false, length = 16) private String severity;
	@Column(nullable = false, length = 16) private String status = "PENDING";
	@Column(nullable = false, length = 16) private String visibility = "IN_REVIEW";
	@Column(length = 254) private String assignedTo;
	@Column(length = 2000) private String internalNote;
	@Column(length = 32) private String decision;
	@Column(name = "reported_by", nullable = false, length = 254) private String reportedBy;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	public ModerationReport() {}
	@PrePersist void timestamps() { createdAt = Instant.now(); updatedAt = createdAt; }
	public Long getId() { return id; }
	public String getContentType() { return contentType; }
	public String getContentTitle() { return contentTitle; }
	public String getContentBody() { return contentBody; }
	public String getContentAuthor() { return contentAuthor; }
	public String getReason() { return reason; }
	public String getCategory() { return category; }
	public String getSeverity() { return severity; }
	public String getStatus() { return status; }
	public String getVisibility() { return visibility; }
	public String getAssignedTo() { return assignedTo; }
	public String getInternalNote() { return internalNote; }
	public String getDecision() { return decision; }
	public String getReportedBy() { return reportedBy; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void create(String type,String title,String body,String author,String reason,String category,String severity,String reporter) {
		this.contentType=type; this.contentTitle=title; this.contentBody=body; this.contentAuthor=author; this.reason=reason;
		this.category=category; this.severity=severity; this.reportedBy=reporter;
	}
	public void update(String severity,String status,String visibility,String assignedTo,String note,String decision) {
		if (severity != null) this.severity=severity;
		if (status != null) this.status=status;
		if (visibility != null) this.visibility=visibility;
		if (assignedTo != null) this.assignedTo=assignedTo;
		if (note != null) this.internalNote=note;
		if (decision != null) this.decision=decision;
		this.updatedAt=Instant.now();
	}
}
