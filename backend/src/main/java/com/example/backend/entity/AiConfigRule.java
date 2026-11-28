package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="ai_config_rules")
public class AiConfigRule {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=80) private String name; @Column(nullable=false,length=24) private String ruleType; @Column(nullable=false,length=700) private String ruleValue; @Column(nullable=false) private boolean enabled=true; @Column(nullable=false) private Instant updatedAt=Instant.now();
 protected AiConfigRule(){} public AiConfigRule(String name,String type,String value,boolean enabled){this.name=name;ruleType=type;ruleValue=value;this.enabled=enabled;}
 public Long getId(){return id;} public String getName(){return name;} public String getRuleType(){return ruleType;} public String getRuleValue(){return ruleValue;} public boolean isEnabled(){return enabled;} public Instant getUpdatedAt(){return updatedAt;} public void update(String name,String value,boolean enabled){this.name=name;ruleValue=value;this.enabled=enabled;updatedAt=Instant.now();}
}
