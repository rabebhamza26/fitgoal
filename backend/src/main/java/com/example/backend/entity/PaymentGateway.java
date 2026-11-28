package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="billing_payment_gateways",uniqueConstraints=@UniqueConstraint(name="uk_gateway_name",columnNames="name"))
public class PaymentGateway {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=60) private String name; @Column(nullable=false,length=20) private String provider; @Column(nullable=false,length=3) private String currency="EUR"; @Column(nullable=false) private boolean enabled; @Column(nullable=false) private Instant updatedAt=Instant.now();
 protected PaymentGateway(){} public PaymentGateway(String name,String provider,String currency,boolean enabled){this.name=name;this.provider=provider;this.currency=currency;this.enabled=enabled;}
 public Long getId(){return id;} public String getName(){return name;} public String getProvider(){return provider;} public String getCurrency(){return currency;} public boolean isEnabled(){return enabled;} public Instant getUpdatedAt(){return updatedAt;} public void update(String name,String provider,String currency,boolean enabled){this.name=name;this.provider=provider;this.currency=currency;this.enabled=enabled;updatedAt=Instant.now();}
}
