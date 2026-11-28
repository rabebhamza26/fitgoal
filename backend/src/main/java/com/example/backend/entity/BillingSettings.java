package com.example.backend.entity;
import java.math.BigDecimal; import jakarta.persistence.*;
@Entity @Table(name="billing_settings")
public class BillingSettings {
 @Id private Long id=1L; @Column(nullable=false,length=3) private String currency="EUR"; @Column(nullable=false,precision=5,scale=2) private BigDecimal taxRate=BigDecimal.ZERO;
 protected BillingSettings(){} public BillingSettings(String currency,BigDecimal rate){this.currency=currency;this.taxRate=rate;}
 public Long getId(){return id;} public String getCurrency(){return currency;} public BigDecimal getTaxRate(){return taxRate;} public void update(String currency,BigDecimal rate){this.currency=currency;this.taxRate=rate;}
}
