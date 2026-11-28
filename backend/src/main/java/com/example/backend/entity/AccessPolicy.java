package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="access_policies")
public class AccessPolicy {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=100) private String name; @Column(nullable=false,length=180) private String routePattern; @Column(nullable=false,length=80) private String permissionKey; @Column(nullable=false,length=8) private String effect; @Column(nullable=false) private boolean enabled=true; @Column(nullable=false) private Instant updatedAt=Instant.now();
 protected AccessPolicy(){} public AccessPolicy(String name,String path,String permission,String effect,boolean enabled){this.name=name;routePattern=path;permissionKey=permission;this.effect=effect;this.enabled=enabled;}
 public Long getId(){return id;} public String getName(){return name;} public String getRoutePattern(){return routePattern;} public String getPermissionKey(){return permissionKey;} public String getEffect(){return effect;} public boolean isEnabled(){return enabled;} public Instant getUpdatedAt(){return updatedAt;} public void update(String name,String path,String permission,String effect,boolean enabled){this.name=name;routePattern=path;permissionKey=permission;this.effect=effect;this.enabled=enabled;updatedAt=Instant.now();}
}
