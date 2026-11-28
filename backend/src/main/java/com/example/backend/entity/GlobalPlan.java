package com.example.backend.entity;
import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;
@Entity @Table(name="global_plans")
public class GlobalPlan {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=100) private String name;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
 @Column(nullable=false,length=3) private String currency;
 @Column(nullable=false) private int durationDays;
 @Column(length=2000) private String description;
 @Column(length=4000) private String content;
 @Column(nullable=false) private boolean active=true;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 protected GlobalPlan(){}
 public GlobalPlan(String name,BigDecimal price,String currency,int days,String description,String content,boolean active){this.name=name;this.price=price;this.currency=currency;this.durationDays=days;this.description=description;this.content=content;this.active=active;}
 public Long getId(){return id;} public String getName(){return name;} public BigDecimal getPrice(){return price;} public String getCurrency(){return currency;} public int getDurationDays(){return durationDays;} public String getDescription(){return description;} public String getContent(){return content;} public boolean isActive(){return active;} public Instant getCreatedAt(){return createdAt;}
 public void update(String name,BigDecimal price,String currency,int days,String description,String content,Boolean active){this.name=name;this.price=price;this.currency=currency;this.durationDays=days;this.description=description;this.content=content;if(active!=null)this.active=active;}
}
