package com.example.backend.entity;

import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name="moderation_terms", uniqueConstraints=@UniqueConstraint(name="uk_moderation_term_kind_value", columnNames={"kind","value"}))
public class ModerationTerm {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@Column(nullable=false,length=16) private String kind;
	@Column(name="`value`",nullable=false,length=100) private String value;
	@Column(length=500) private String description;
	@Column(nullable=false) private Instant createdAt;
	protected ModerationTerm() {}
	public ModerationTerm(String kind,String value,String description) { this.kind=kind; this.value=value; this.description=description; this.createdAt=Instant.now(); }
	public Long getId(){return id;} public String getKind(){return kind;} public String getValue(){return value;} public String getDescription(){return description;} public Instant getCreatedAt(){return createdAt;}
}
