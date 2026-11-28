package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record AiRuleRequest(@NotBlank @Size(max=80) String name,@NotBlank @Pattern(regexp="FILTER|QUOTA|MODERATION") String ruleType,@NotBlank @Size(max=700) String ruleValue,boolean enabled){}
