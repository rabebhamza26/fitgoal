package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record ScheduledReportRequest(@NotBlank @Size(max=100) String name,@NotBlank @Email String email,@NotBlank @Pattern(regexp="DAILY|WEEKLY|MONTHLY") String frequency,@NotBlank @Size(max=300) String metrics,Boolean enabled){}
