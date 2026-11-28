package com.example.backend.entity;
import java.time.Instant;
import jakarta.persistence.*;
@Entity
@Table(name="moderation_actions", indexes=@Index(name="idx_moderation_action_report_time",columnList="report_id,occurred_at"))
public class ModerationAction {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@Column(name="report_id",nullable=false) private Long reportId;
	@Column(name="admin_email",nullable=false,length=254) private String adminEmail;
	@Column(nullable=false,length=40) private String action;
	@Column(length=1000) private String details;
	@Column(name="occurred_at",nullable=false) private Instant occurredAt=Instant.now();
	protected ModerationAction(){}
	public ModerationAction(Long reportId,String adminEmail,String action,String details){this.reportId=reportId;this.adminEmail=adminEmail;this.action=action;this.details=details;}
	public Long getId(){return id;} public Long getReportId(){return reportId;} public String getAdminEmail(){return adminEmail;} public String getAction(){return action;} public String getDetails(){return details;} public Instant getOccurredAt(){return occurredAt;}
}
