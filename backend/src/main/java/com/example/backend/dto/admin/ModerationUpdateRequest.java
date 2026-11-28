package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record ModerationUpdateRequest(
 @Pattern(regexp="LOW|MEDIUM|HIGH|CRITICAL") String severity,
 @Pattern(regexp="PENDING|RESOLVED|REJECTED") String status,
 @Pattern(regexp="VISIBLE|HIDDEN|IN_REVIEW") String visibility,
 @Email @Size(max=254) String assignedTo,
 @Size(max=2000) String internalNote,
 @Size(max=1000) String decision) {}
