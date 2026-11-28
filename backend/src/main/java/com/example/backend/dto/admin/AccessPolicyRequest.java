package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record AccessPolicyRequest(@NotBlank @Size(max=100) String name,@NotBlank @Pattern(regexp="^/api/admin/[A-Za-z0-9_/*{}.-]+$") @Size(max=180) String routePattern,@NotBlank @Size(max=80) String permissionKey,@NotBlank @Pattern(regexp="ALLOW|DENY") String effect,boolean enabled){}
