package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record ModerationTermRequest(@NotBlank @Pattern(regexp="CATEGORY|RULE") String kind,@NotBlank @Size(max=100) String value,@Size(max=500) String description) {}
