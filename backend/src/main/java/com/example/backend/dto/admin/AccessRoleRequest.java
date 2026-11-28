package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record AccessRoleRequest(@NotBlank @Size(max=60) String name,@Size(max=300) String description,@NotNull @Size(max=1200) String permissionKeys,boolean active){}
