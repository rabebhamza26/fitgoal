package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="analytics_dashboards")
public class AnalyticsDashboard {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=100) private String name; @Column(nullable=false,length=500) private String kpis; @Column(length=1000) private String sharedWith; @Column(nullable=false) private Instant updatedAt=Instant.now();
 protected AnalyticsDashboard(){} public AnalyticsDashboard(String name,String kpis,String sharedWith){this.name=name;this.kpis=kpis;this.sharedWith=sharedWith;}
 public Long getId(){return id;} public String getName(){return name;} public String getKpis(){return kpis;} public String getSharedWith(){return sharedWith;} public Instant getUpdatedAt(){return updatedAt;} public void update(String name,String kpis,String sharedWith){this.name=name;this.kpis=kpis;this.sharedWith=sharedWith;this.updatedAt=Instant.now();}
}
