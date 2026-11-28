package com.example.backend.entity;
import java.math.BigDecimal; import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="ai_cost_alerts")
public class AiCostAlert {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=254) private String email; @Column(nullable=false,precision=12,scale=4) private BigDecimal monthlyLimit; @Column(nullable=false) private boolean enabled=true; @Column private Instant notifiedAt;
 protected AiCostAlert(){} public AiCostAlert(String email,BigDecimal limit){this.email=email;monthlyLimit=limit;} public Long getId(){return id;} public String getEmail(){return email;} public BigDecimal getMonthlyLimit(){return monthlyLimit;} public boolean isEnabled(){return enabled;} public Instant getNotifiedAt(){return notifiedAt;} public void update(BigDecimal limit,boolean enabled){monthlyLimit=limit;this.enabled=enabled;} public void markNotified(){notifiedAt=Instant.now();}
}
