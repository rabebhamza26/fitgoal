package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record PermissionDefinitionRequest(@NotBlank @Pattern(regexp="[a-z][a-z0-9_-]*:[a-z][a-z0-9_-]*") @Size(max=80) String key,@NotBlank @Size(max=60) String module,@NotBlank @Size(max=240) String description){}
