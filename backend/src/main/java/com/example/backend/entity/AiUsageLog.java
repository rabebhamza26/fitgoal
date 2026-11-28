package com.example.backend.entity;
import java.math.BigDecimal; import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="ai_usage_logs",indexes=@Index(name="idx_ai_usage_created",columnList="created_at"))
public class AiUsageLog {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(name="model_id") private Long modelId; @Column(nullable=false,length=40) private String feature; @Column(nullable=false) private int requests=1; @Column(nullable=false) private long tokens; @Column(nullable=false,precision=12,scale=6) private BigDecimal estimatedCost; @Column(nullable=false,length=20) private String outcome; @Column(nullable=false) private Instant createdAt=Instant.now();
 protected AiUsageLog(){} public AiUsageLog(Long modelId,String feature,int requests,long tokens,BigDecimal cost,String outcome){this.modelId=modelId;this.feature=feature;this.requests=requests;this.tokens=tokens;estimatedCost=cost;this.outcome=outcome;}
 public Long getId(){return id;} public Long getModelId(){return modelId;} public String getFeature(){return feature;} public int getRequests(){return requests;} public long getTokens(){return tokens;} public BigDecimal getEstimatedCost(){return estimatedCost;} public String getOutcome(){return outcome;} public Instant getCreatedAt(){return createdAt;}
}
