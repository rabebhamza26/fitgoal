package com.example.backend.entity;
import jakarta.persistence.*;
@Entity @Table(name="access_permissions",uniqueConstraints=@UniqueConstraint(name="uk_permission_key",columnNames="permission_key"))
public class PermissionDefinition {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(name="permission_key",nullable=false,length=80) private String key; @Column(nullable=false,length=60) private String module; @Column(nullable=false,length=240) private String description;
 protected PermissionDefinition(){} public PermissionDefinition(String key,String module,String description){this.key=key;this.module=module;this.description=description;} public Long getId(){return id;} public String getKey(){return key;} public String getModule(){return module;} public String getDescription(){return description;} public void update(String module,String description){this.module=module;this.description=description;}
}
