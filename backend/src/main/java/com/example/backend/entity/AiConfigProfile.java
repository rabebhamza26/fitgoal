package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="ai_config_profiles")
public class AiConfigProfile {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=80) private String name; @Column(nullable=false) private int requestsPerDay; @Column(nullable=false) private int maxTokens; @Column private Long modelId; @Column(length=700) private String features; @Column(nullable=false) private Instant updatedAt=Instant.now();
 protected AiConfigProfile(){} public AiConfigProfile(String name,int quota,int maxTokens,Long modelId,String features){this.name=name;requestsPerDay=quota;this.maxTokens=maxTokens;this.modelId=modelId;this.features=features;}
 public Long getId(){return id;} public String getName(){return name;} public int getRequestsPerDay(){return requestsPerDay;} public int getMaxTokens(){return maxTokens;} public Long getModelId(){return modelId;} public String getFeatures(){return features;} public Instant getUpdatedAt(){return updatedAt;} public void update(String name,int quota,int maxTokens,Long modelId,String features){this.name=name;requestsPerDay=quota;this.maxTokens=maxTokens;this.modelId=modelId;this.features=features;updatedAt=Instant.now();}
}
