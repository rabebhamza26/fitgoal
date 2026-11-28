package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="global_subscriptions",indexes=@Index(name="idx_billing_subscription_status_expiry",columnList="status,expires_at"))
public class GlobalSubscription {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=254) private String customerEmail; @Column(length=254) private String coachEmail; @Column(nullable=false) private Long planId;
 @Column(nullable=false,length=20) private String status="PENDING"; @Column(nullable=false) private Instant startsAt; @Column(nullable=false,name="expires_at") private Instant expiresAt; @Column(length=40) private String discountCode; @Column(length=1000) private String cancellationReason; @Column(nullable=false) private Instant createdAt=Instant.now();
 protected GlobalSubscription(){} public GlobalSubscription(String customer,String coach,Long plan,Instant starts,Instant expires,String discount){customerEmail=customer;coachEmail=coach;planId=plan;startsAt=starts;expiresAt=expires;discountCode=discount;}
 public Long getId(){return id;} public String getCustomerEmail(){return customerEmail;} public String getCoachEmail(){return coachEmail;} public Long getPlanId(){return planId;} public String getStatus(){return status;} public Instant getStartsAt(){return startsAt;} public Instant getExpiresAt(){return expiresAt;} public String getDiscountCode(){return discountCode;} public String getCancellationReason(){return cancellationReason;} public Instant getCreatedAt(){return createdAt;}
 public void setStatus(String value){status=value;} public void adjustExpiry(Instant value){expiresAt=value;} public void setCancellationReason(String value){cancellationReason=value;}
}
