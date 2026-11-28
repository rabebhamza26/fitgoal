package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="ai_config_history")
public class AiConfigHistory {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=254) private String actor; @Column(nullable=false,length=100) private String action; @Column(length=2000) private String details; @Column(nullable=false) private Instant createdAt=Instant.now();
 protected AiConfigHistory(){} public AiConfigHistory(String actor,String action,String details){this.actor=actor;this.action=action;this.details=details;} public Long getId(){return id;} public String getActor(){return actor;} public String getAction(){return action;} public String getDetails(){return details;} public Instant getCreatedAt(){return createdAt;}
}
