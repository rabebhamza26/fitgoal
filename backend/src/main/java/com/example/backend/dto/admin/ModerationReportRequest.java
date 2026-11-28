package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record ModerationReportRequest(
 @NotBlank @Pattern(regexp="PROGRAM|MESSAGE|REVIEW") String contentType,
 @NotBlank @Size(max=180) String contentTitle,
 @NotBlank @Size(max=10000) String contentBody,
 @Email @Size(max=254) String contentAuthor,
 @NotBlank @Size(max=500) String reason,
 @NotBlank @Size(max=30) String category,
 @NotBlank @Pattern(regexp="LOW|MEDIUM|HIGH|CRITICAL") String severity) {}
