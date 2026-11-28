package com.example.backend.entity;
import java.math.BigDecimal; import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="billing_discount_codes",uniqueConstraints=@UniqueConstraint(name="uk_discount_code",columnNames="code"))
public class DiscountCode {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=40) private String code;
 @Column(nullable=false,precision=5,scale=2) private BigDecimal percentOff; @Column private Instant expiresAt; @Column(nullable=false) private boolean active=true; @Column(length=300) private String description; @Column(nullable=false) private Instant createdAt=Instant.now();
 protected DiscountCode(){} public DiscountCode(String code,BigDecimal percent,Instant expiresAt,String description){this.code=code;this.percentOff=percent;this.expiresAt=expiresAt;this.description=description;}
 public Long getId(){return id;} public String getCode(){return code;} public BigDecimal getPercentOff(){return percentOff;} public Instant getExpiresAt(){return expiresAt;} public boolean isActive(){return active;} public String getDescription(){return description;} public Instant getCreatedAt(){return createdAt;} public void update(BigDecimal percent,Instant expiry,Boolean active,String description){if(percent!=null)percentOff=percent;if(expiry!=null)expiresAt=expiry;if(active!=null)this.active=active;if(description!=null)this.description=description;}
}
