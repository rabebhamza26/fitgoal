package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="analytics_scheduled_reports")
public class ScheduledAnalyticsReport {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=100) private String name; @Column(nullable=false,length=254) private String email; @Column(nullable=false,length=20) private String frequency; @Column(nullable=false,length=300) private String metrics; @Column(nullable=false) private boolean enabled=true; @Column(nullable=false) private Instant nextRunAt=Instant.now(); @Column private Instant lastRunAt;
 protected ScheduledAnalyticsReport(){} public ScheduledAnalyticsReport(String name,String email,String frequency,String metrics){this.name=name;this.email=email;this.frequency=frequency;this.metrics=metrics;}
 public Long getId(){return id;} public String getName(){return name;} public String getEmail(){return email;} public String getFrequency(){return frequency;} public String getMetrics(){return metrics;} public boolean isEnabled(){return enabled;} public Instant getNextRunAt(){return nextRunAt;} public Instant getLastRunAt(){return lastRunAt;}
 public void update(String name,String email,String frequency,String metrics,Boolean enabled){this.name=name;this.email=email;this.frequency=frequency;this.metrics=metrics;if(enabled!=null)this.enabled=enabled;this.nextRunAt=Instant.now();}
 public void markSent(){lastRunAt=Instant.now();nextRunAt=switch(frequency){case "DAILY"->lastRunAt.plusSeconds(86400);case "WEEKLY"->lastRunAt.plusSeconds(604800);default->lastRunAt.plusSeconds(2592000);};}
}
