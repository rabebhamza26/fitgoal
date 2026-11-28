package com.example.backend.entity;
import java.math.BigDecimal; import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="analytics_alerts")
public class AnalyticsAlert {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=100) private String name; @Column(nullable=false,length=20) private String metric; @Column(nullable=false,length=10) private String comparison; @Column(nullable=false,precision=14,scale=2) private BigDecimal threshold; @Column(nullable=false,length=254) private String recipient; @Column(nullable=false) private boolean enabled=true; @Column private Instant lastTriggeredAt;
 protected AnalyticsAlert(){} public AnalyticsAlert(String name,String metric,String comparison,BigDecimal threshold,String recipient){this.name=name;this.metric=metric;this.comparison=comparison;this.threshold=threshold;this.recipient=recipient;}
 public Long getId(){return id;} public String getName(){return name;} public String getMetric(){return metric;} public String getComparison(){return comparison;} public BigDecimal getThreshold(){return threshold;} public String getRecipient(){return recipient;} public boolean isEnabled(){return enabled;} public Instant getLastTriggeredAt(){return lastTriggeredAt;}
 public void update(String name,String metric,String comparison,BigDecimal threshold,String recipient,Boolean enabled){this.name=name;this.metric=metric;this.comparison=comparison;this.threshold=threshold;this.recipient=recipient;if(enabled!=null)this.enabled=enabled;}
 public void markTriggered(){lastTriggeredAt=Instant.now();}
}
