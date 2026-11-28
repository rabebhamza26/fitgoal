package com.example.backend.entity;
import java.time.Instant; import jakarta.persistence.*;
@Entity @Table(name="access_roles",uniqueConstraints=@UniqueConstraint(name="uk_access_role_name",columnNames="name"))
public class CustomAccessRole {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,length=60) private String name; @Column(length=300) private String description; @Column(nullable=false,length=1200) private String permissionKeys=""; @Column(nullable=false) private boolean active=true; @Column(nullable=false) private Instant updatedAt=Instant.now();
 protected CustomAccessRole(){} public CustomAccessRole(String name,String description,String keys,boolean active){this.name=name;this.description=description;permissionKeys=keys;this.active=active;}
 public Long getId(){return id;} public String getName(){return name;} public String getDescription(){return description;} public String getPermissionKeys(){return permissionKeys;} public boolean isActive(){return active;} public Instant getUpdatedAt(){return updatedAt;} public void update(String name,String description,String keys,boolean active){this.name=name;this.description=description;permissionKeys=keys;this.active=active;updatedAt=Instant.now();}
}
