package com.example.backend.dto.admin;
import com.example.backend.entity.Role; import jakarta.validation.constraints.NotNull;
public record AssignBaseRoleRequest(@NotNull Role role){}
